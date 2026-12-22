package com.apartment.finance.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 缴费流水（payment_record，D26）：一个支付订单只生成一条流水。
 */
@Data
public class PaymentRecord {

    private Long id;

    private Long orderId;

    private Long billId;

    private Long ownerId;

    private BigDecimal amount;

    private String recordNo;

    /** MOCK 模拟支付 / OFFLINE 物业线下收款 */
    private String payMethod;

    private LocalDateTime paidAt;

    /** 线下收款时的经办人 */
    private Long operatorId;

    private String remark;

    private LocalDateTime createdAt;
}
