package com.apartment.finance.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款申请（refund_request，D27）：request_key 唯一，保证重复提交不会生成多条申请。
 */
@Data
public class RefundRequest {

    private Long id;

    private String requestNo;

    private Long billId;

    private Long ownerId;

    /** 原支付订单，用于退款溯源，历史数据缺失时为空 */
    private Long paymentOrderId;

    /** 退款金额，只支持整单退款 */
    private BigDecimal amount;

    private String reason;

    /** PENDING / APPROVED / REJECTED */
    private String requestStatus;

    private String requestKey;

    /** 审批人 */
    private Long operatorId;

    private String auditRemark;

    private LocalDateTime auditedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
