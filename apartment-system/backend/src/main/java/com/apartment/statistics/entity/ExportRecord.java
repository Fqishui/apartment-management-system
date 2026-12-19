package com.apartment.statistics.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 导出记录（export_record，D14）
 */
@Data
public class ExportRecord {

    private Long id;
    private Long adminId;
    private String statCondition;
    private String dataScope;
    private Integer recordCount;
    private LocalDateTime exportedAt;
    private String fileToken;

    /** SUCCESS / FAILED */
    private String processResult;
}
