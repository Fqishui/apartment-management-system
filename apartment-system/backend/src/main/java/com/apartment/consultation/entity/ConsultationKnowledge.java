package com.apartment.consultation.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 咨询知识（consultation_knowledge，D12）
 */
@Data
public class ConsultationKnowledge {

    private Long id;
    private Long categoryId;
    private String standardQuestion;
    private String keywords;
    private String answerText;

    /** COMMON / ROOM / APPLICATION */
    private String applyScope;

    /** ENABLED / DISABLED */
    private String validStatus;

    private LocalDateTime updatedAt;

    /** 列表展示用的分类名称 */
    private String categoryName;
}
