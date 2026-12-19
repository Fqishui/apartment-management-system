package com.apartment.consultation.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeCategory {

    private Long id;
    private String categoryCode;
    private String categoryName;
    private Integer displayOrder;

    /** ENABLED / DISABLED */
    private String categoryStatus;

    private LocalDateTime updatedAt;
}
