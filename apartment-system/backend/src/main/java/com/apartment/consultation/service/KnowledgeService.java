package com.apartment.consultation.service;

import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.consultation.dto.CategorySaveRequest;
import com.apartment.consultation.dto.KnowledgeSaveRequest;
import com.apartment.consultation.entity.ConsultationKnowledge;
import com.apartment.consultation.entity.KnowledgeCategory;
import com.apartment.consultation.mapper.KnowledgeMapper;
import com.apartment.log.OperationLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 知识库维护：分类 + 知识条目。
 */
@Service
public class KnowledgeService {

    private static final String MODULE_KNOWLEDGE = "KNOWLEDGE";

    private final KnowledgeMapper knowledgeMapper;
    private final OperationLogMapper operationLogMapper;

    public KnowledgeService(KnowledgeMapper knowledgeMapper, OperationLogMapper operationLogMapper) {
        this.knowledgeMapper = knowledgeMapper;
        this.operationLogMapper = operationLogMapper;
    }

    public List<KnowledgeCategory> listCategories() {
        return knowledgeMapper.listCategories();
    }

    @Transactional
    public Long createCategory(Long adminId, CategorySaveRequest request) {
        KnowledgeCategory category = new KnowledgeCategory();
        category.setCategoryCode(request.getCategoryCode());
        category.setCategoryName(request.getCategoryName());
        category.setDisplayOrder(request.getDisplayOrder() == null ? 0 : request.getDisplayOrder());
        category.setCategoryStatus("ENABLED");
        knowledgeMapper.insertCategory(category);
        operationLogMapper.insert(adminId, MODULE_KNOWLEDGE, "CREATE_CATEGORY", category.getId(), "SUCCESS");
        return category.getId();
    }

    @Transactional
    public void updateCategory(Long adminId, Long id, CategorySaveRequest request) {
        KnowledgeCategory category = knowledgeMapper.findCategoryById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识分类不存在");
        }
        category.setCategoryName(request.getCategoryName());
        if (request.getDisplayOrder() != null) {
            category.setDisplayOrder(request.getDisplayOrder());
        }
        knowledgeMapper.updateCategory(category);
        operationLogMapper.insert(adminId, MODULE_KNOWLEDGE, "UPDATE_CATEGORY", id, "SUCCESS");
    }

    public PageResult<ConsultationKnowledge> page(Long categoryId, String validStatus, String keyword,
                                                  int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = knowledgeMapper.countPage(categoryId, validStatus, keyword);
        List<ConsultationKnowledge> list = knowledgeMapper.page(categoryId, validStatus, keyword,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    @Transactional
    public Long create(Long adminId, KnowledgeSaveRequest request) {
        requireCategory(request.getCategoryId());

        ConsultationKnowledge knowledge = new ConsultationKnowledge();
        knowledge.setCategoryId(request.getCategoryId());
        knowledge.setStandardQuestion(request.getStandardQuestion());
        knowledge.setKeywords(request.getKeywords());
        knowledge.setAnswerText(request.getAnswerText());
        knowledge.setApplyScope(request.getApplyScope() == null ? "COMMON" : request.getApplyScope());
        knowledge.setValidStatus(request.getValidStatus() == null ? "ENABLED" : request.getValidStatus());
        knowledgeMapper.insert(knowledge);
        operationLogMapper.insert(adminId, MODULE_KNOWLEDGE, "CREATE_KNOWLEDGE", knowledge.getId(), "SUCCESS");
        return knowledge.getId();
    }

    @Transactional
    public void update(Long adminId, Long id, KnowledgeSaveRequest request) {
        ConsultationKnowledge knowledge = knowledgeMapper.findById(id);
        if (knowledge == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识条目不存在");
        }
        requireCategory(request.getCategoryId());

        knowledge.setCategoryId(request.getCategoryId());
        knowledge.setStandardQuestion(request.getStandardQuestion());
        knowledge.setKeywords(request.getKeywords());
        knowledge.setAnswerText(request.getAnswerText());
        if (request.getApplyScope() != null) {
            knowledge.setApplyScope(request.getApplyScope());
        }
        if (request.getValidStatus() != null) {
            knowledge.setValidStatus(request.getValidStatus());
        }
        knowledgeMapper.update(knowledge);
        operationLogMapper.insert(adminId, MODULE_KNOWLEDGE, "UPDATE_KNOWLEDGE", id, "SUCCESS");
    }

    @Transactional
    public void toggleStatus(Long adminId, Long id, boolean enabled) {
        if (knowledgeMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识条目不存在");
        }
        knowledgeMapper.updateStatus(id, enabled ? "ENABLED" : "DISABLED");
        operationLogMapper.insert(adminId, MODULE_KNOWLEDGE,
                enabled ? "ENABLE_KNOWLEDGE" : "DISABLE_KNOWLEDGE", id, "SUCCESS");
    }

    @Transactional
    public void delete(Long adminId, Long id) {
        if (knowledgeMapper.findById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识条目不存在");
        }
        knowledgeMapper.deleteById(id);
        operationLogMapper.insert(adminId, MODULE_KNOWLEDGE, "DELETE_KNOWLEDGE", id, "SUCCESS");
    }

    private void requireCategory(Long categoryId) {
        KnowledgeCategory category = knowledgeMapper.findCategoryById(categoryId);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识分类不存在");
        }
    }
}
