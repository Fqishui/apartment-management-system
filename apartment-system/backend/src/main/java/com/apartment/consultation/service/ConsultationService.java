package com.apartment.consultation.service;

import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.consultation.client.GlmChatClient;
import com.apartment.consultation.dto.AskRequest;
import com.apartment.consultation.entity.ConsultationKnowledge;
import com.apartment.consultation.entity.DialogueRecord;
import com.apartment.consultation.entity.DialogueSession;
import com.apartment.consultation.mapper.DialogueMapper;
import com.apartment.consultation.mapper.KnowledgeMapper;
import com.apartment.consultation.vo.AskResultVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 智能咨询：优先在本地知识库中按关键词加权检索，命中返回标准答复；
 * 未命中时调用智谱 GLM 生成答复，外部服务不可用则回退到兜底话术并记录问题待人工补充。
 * 知识库答复可控可解释，大模型答复仅作为补充。
 */
@Service
public class ConsultationService {

    private static final Logger log = LoggerFactory.getLogger(ConsultationService.class);

    /** 命中阈值：低于该分数视为未识别，避免单个短关键词误配 */
    private static final int MIN_SCORE = 4;

    private static final String NO_MATCH_ANSWER =
            "暂未找到相关说明，该问题已记录。管理人员补充说明后可再次咨询，也可以联系前台协助处理。";

    /** 未配置模型密钥时的提示，避免把“未启用智能问答”说成“没有相关资料” */
    private static final String AI_UNAVAILABLE_ANSWER =
            "智能问答暂未启用（缺少模型密钥）。你可以先查看公告，或联系物业前台协助处理。";

    private static final List<String> GREETINGS = List.of(
            "你好", "您好", "hi", "hello", "嗨", "在吗", "在么", "有人吗",
            "早上好", "上午好", "下午好", "晚上好");

    private static final List<String> THANKS = List.of("谢谢", "多谢", "感谢", "谢谢你", "感谢你");

    private static final List<String> BYE = List.of("再见", "拜拜", "bye");

    private final DialogueMapper dialogueMapper;
    private final KnowledgeMapper knowledgeMapper;
    private final GlmChatClient glmChatClient;

    public ConsultationService(DialogueMapper dialogueMapper, KnowledgeMapper knowledgeMapper,
                               GlmChatClient glmChatClient) {
        this.dialogueMapper = dialogueMapper;
        this.knowledgeMapper = knowledgeMapper;
        this.glmChatClient = glmChatClient;
    }

    /**
     * 提问：会话为空时新建会话，答复与依据一并写入对话记录。
     */
    @Transactional
    public AskResultVO ask(Long ownerId, AskRequest request) {
        String question = request.getQuestion().trim();
        DialogueSession session = resolveSession(ownerId, request.getSessionId(), question);

        Match match = match(question);
        // 寒暄类问题直接答复，不必查知识库，也不必调用大模型
        String smallTalk = smallTalkAnswer(question);
        // 知识库未命中且不是寒暄时才调用大模型，命中知识库时保持答复完全可控
        String aiAnswer = match.knowledge == null && smallTalk == null
                ? askAi(session.getId(), question)
                : null;
        DialogueRecord record = new DialogueRecord();
        record.setSessionId(session.getId());
        record.setOwnerId(ownerId);
        record.setQuestionText(question);
        if (match.knowledge != null) {
            record.setAnswerText(match.knowledge.getAnswerText());
            record.setSourceRefs("[\"knowledge:" + match.knowledge.getId() + "\"]");
            record.setProcessResult("ANSWERED");
        } else if (smallTalk != null) {
            record.setAnswerText(smallTalk);
            record.setSourceRefs("[\"system:smalltalk\"]");
            record.setProcessResult("ANSWERED");
        } else if (aiAnswer != null) {
            // 库表约束只允许 ANSWERED / NO_MATCH，AI 答复同样记为已答复，通过 source_refs 区分来源
            record.setAnswerText(aiAnswer);
            record.setSourceRefs("[\"ai:" + glmChatClient.getModel() + "\"]");
            record.setProcessResult("ANSWERED");
        } else {
            // 未配置密钥与调用失败要区分开，否则业主会误以为知识库里确实没有答案
            record.setAnswerText(glmChatClient.isAvailable() ? NO_MATCH_ANSWER : AI_UNAVAILABLE_ANSWER);
            record.setSourceRefs(null);
            record.setProcessResult("NO_MATCH");
        }
        dialogueMapper.insertRecord(record);
        dialogueMapper.touchSession(session.getId());

        AskResultVO vo = new AskResultVO();
        vo.setSessionId(session.getId());
        vo.setRecordId(record.getId());
        vo.setMatched(match.knowledge != null);
        vo.setAnswerSource(match.knowledge != null
                ? "KNOWLEDGE"
                : smallTalk != null ? "SYSTEM" : (aiAnswer != null ? "AI" : "NONE"));
        vo.setStandardQuestion(match.knowledge == null ? null : match.knowledge.getStandardQuestion());
        vo.setAnswerText(record.getAnswerText());
        vo.setSourceRefs(record.getSourceRefs());
        vo.setProcessResult(record.getProcessResult());
        return vo;
    }

    public List<DialogueSession> listSessions(Long ownerId) {
        return dialogueMapper.listSessions(ownerId);
    }

    /**
     * 查看会话历史：只能查看本人会话。
     */
    public List<DialogueRecord> listRecords(Long ownerId, Long sessionId) {
        DialogueSession session = dialogueMapper.findSession(sessionId);
        if (session == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
        }
        if (!session.getOwnerId().equals(ownerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能查看本人的咨询记录");
        }
        return dialogueMapper.listRecords(sessionId);
    }

    @Transactional
    public void closeSession(Long ownerId, Long sessionId) {
        if (dialogueMapper.findSession(sessionId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
        }
        if (dialogueMapper.closeSession(sessionId, ownerId) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "该会话已结束");
        }
    }

    /**
     * 管理端：未命中问题列表，用于补充知识库。
     */
    public PageResult<DialogueRecord> unmatchedPage(String keyword, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = dialogueMapper.countUnmatched(keyword);
        List<DialogueRecord> list = dialogueMapper.pageUnmatched(keyword, (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    // ---------------- 内部方法 ----------------

    /**
     * 知识库未命中时调用 GLM 生成答复：携带最近 3 轮对话与知识库摘要作为上下文。
     * 任何异常都返回 null，由调用方回退到兜底话术。
     */
    private String askAi(Long sessionId, String question) {
        if (!glmChatClient.isAvailable()) {
            return null;
        }
        try {
            List<Map<String, String>> history = new ArrayList<>();
            List<DialogueRecord> records = dialogueMapper.listRecords(sessionId);
            int from = Math.max(0, records.size() - 6);
            for (int i = from; i < records.size(); i++) {
                DialogueRecord item = records.get(i);
                if (item.getQuestionText() != null && !item.getQuestionText().isBlank()) {
                    history.add(Map.of("role", "user", "content", item.getQuestionText()));
                }
                if (item.getAnswerText() != null && !item.getAnswerText().isBlank()) {
                    history.add(Map.of("role", "assistant", "content", item.getAnswerText()));
                }
            }
            String answer = glmChatClient.chat(buildSystemPrompt(), history, question);
            if (answer == null) {
                log.warn("GLM 未返回有效答复，回退到兜底话术，sessionId={}", sessionId);
            }
            return answer;
        } catch (Exception e) {
            log.warn("调用 GLM 生成答复失败：{}", e.getMessage());
            return null;
        }
    }

    /** 系统提示词：限定角色与答复边界，并注入知识库摘要作为参考资料 */
    private String buildSystemPrompt() {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是住宅公寓管理系统的在线客服助手，服务对象是小区业主。")
                .append("请用中文礼貌、简洁地回答（不超过150字），只讨论入住、退房、门禁、公告、访客、车辆、费用等物业相关问题。")
                .append("涉及个人隐私、具体账单金额或系统中查不到的信息时，引导业主联系物业前台或管理员，不要编造。\n");
        List<ConsultationKnowledge> knowledgeList = knowledgeMapper.listEnabled();
        if (!knowledgeList.isEmpty()) {
            prompt.append("可参考的物业标准问答：\n");
            int limit = Math.min(knowledgeList.size(), 12);
            for (int i = 0; i < limit; i++) {
                ConsultationKnowledge item = knowledgeList.get(i);
                prompt.append("- 问：").append(item.getStandardQuestion())
                        .append(" 答：").append(abbreviate(item.getAnswerText(), 120)).append('\n');
            }
        }
        return prompt.toString();
    }

    private String abbreviate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) + "…" : trimmed;
    }

    private DialogueSession resolveSession(Long ownerId, Long sessionId, String question) {
        if (sessionId != null) {
            DialogueSession session = dialogueMapper.findSession(sessionId);
            if (session == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "会话不存在");
            }
            if (!session.getOwnerId().equals(ownerId)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "只能在本人的会话中提问");
            }
            if (!"ACTIVE".equals(session.getSessionStatus())) {
                throw new BusinessException(ResultCode.CONFLICT, "会话已结束，请新建会话");
            }
            return session;
        }
        DialogueSession session = new DialogueSession();
        session.setOwnerId(ownerId);
        session.setSessionTitle(question.length() > 20 ? question.substring(0, 20) : question);
        dialogueMapper.insertSession(session);
        return session;
    }

    /**
     * 关键词加权匹配：关键词命中按长度计分，标准问题完全包含额外加分，取最高分。
     */
    private Match match(String question) {
        String normalizedQuestion = normalize(question);
        Match best = new Match(null, 0);
        if (normalizedQuestion.isEmpty()) {
            return best;
        }

        for (ConsultationKnowledge knowledge : knowledgeMapper.listEnabled()) {
            int score = 0;
            int hits = 0;
            String keywords = knowledge.getKeywords();
            if (keywords != null) {
                for (String item : keywords.split("[,，、;；\\s]+")) {
                    String keyword = normalize(item);
                    if (keyword.isEmpty()) {
                        continue;
                    }
                    if (normalizedQuestion.contains(keyword)) {
                        hits++;
                        // 关键词越长越具体，权重越高
                        if (keyword.length() >= 3) {
                            score += 3;
                        } else if (keyword.length() == 2) {
                            score += 2;
                        } else {
                            score += 1;
                        }
                    }
                }
            }
            // 命中即加分，保证"火锅店"这类只含一个关键词的提问也能识别
            if (hits > 0) {
                score += 2;
            }
            String standard = normalize(knowledge.getStandardQuestion());
            if (!standard.isEmpty()
                    && (normalizedQuestion.contains(standard) || standard.contains(normalizedQuestion))) {
                score += 4;
            }
            if (score > best.score) {
                best = new Match(knowledge, score);
            }
        }
        if (best.score < MIN_SCORE) {
            return new Match(null, best.score);
        }
        return best;
    }

    /** 寒暄与客套话：直接给固定答复，保证「你好」这类问题也有自然回应 */
    private String smallTalkAnswer(String question) {
        String key = normalize(question);
        if (key.isEmpty() || key.length() > 12) {
            return null;
        }
        if (GREETINGS.contains(key)) {
            return "你好，我是公寓服务助手。入住、退房、门禁、公告、访客、车辆和缴费的问题都可以直接问我。";
        }
        if (THANKS.contains(key)) {
            return "不客气，还有其他问题随时问我。";
        }
        if (BYE.contains(key)) {
            return "再见，祝你生活愉快。";
        }
        return null;
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    private static class Match {

        private final ConsultationKnowledge knowledge;
        private final int score;

        private Match(ConsultationKnowledge knowledge, int score) {
            this.knowledge = knowledge;
            this.score = score;
        }
    }
}
