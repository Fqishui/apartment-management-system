package com.apartment.finance.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款流水（refund_record，D28）：只增不改，与缴费流水对称，一个申请只生成一条流水。
 */
@Data
public class RefundRecord {

    private Long id;

    private String refundNo;

    private Long requestId;

    private Long billId;

    private Long ownerId;

    private BigDecimal amount;

    /** 退款方式，当前仅 MOCK 模拟退款 */
    private String refundMethod;

    private LocalDateTime refundedAt;

    /** 经办人 */
    private Long operatorId;

    private String remark;

    private LocalDateTime createdAt;
}
