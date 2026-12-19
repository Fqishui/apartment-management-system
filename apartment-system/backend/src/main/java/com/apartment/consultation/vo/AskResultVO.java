package com.apartment.consultation.vo;

import lombok.Data;

@Data
public class AskResultVO {

    private Long sessionId;
    private Long recordId;

    /** 是否命中知识库 */
    private Boolean matched;

    private String standardQuestion;
    private String answerText;

    /** 依据标识，如 ["knowledge:12"]；未命中为空 */
    private String sourceRefs;

    /** ANSWERED / NO_MATCH */
    private String processResult;

    /** 答复来源：KNOWLEDGE 知识库 / AI 大模型 / NONE 未命中 */
    private String answerSource;
}
