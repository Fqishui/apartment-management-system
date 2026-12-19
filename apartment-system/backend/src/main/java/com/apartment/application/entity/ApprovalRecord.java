package com.apartment.application.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审批记录（approval_record，D6）：只追加，不覆盖历史意见。
 */
@Data
public class ApprovalRecord {

    private Long id;
    private Long applicationId;
    private Long adminId;

    /** REVIEW 审核 / COMPLETE 办结 */
    private String processStage;

    /** APPROVED / REJECTED / COMPLETED */
    private String processResult;

    private String opinion;
    private LocalDateTime processedAt;
}
