package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款申请视图：业主端与物业端共用，物业端额外带出业主姓名与房间信息。
 */
@Data
public class RefundVO {

    private Long id;
    private String requestNo;

    private Long billId;
    private String billNo;

    private String feeType;
    private String feeTypeName;
    private String period;

    private BigDecimal amount;

    /** PENDING / APPROVED / REJECTED */
    private String requestStatus;

    private String reason;
    private String auditRemark;

    /** 申请时间 */
    private LocalDateTime appliedAt;
    /** 审批时间 */
    private LocalDateTime auditedAt;

    /** 审批通过后生成的退款凭证编号 */
    private String refundNo;
    private LocalDateTime refundedAt;

    private Long ownerId;
    private String ownerName;
    private String buildingName;
    private String roomNumber;
}
