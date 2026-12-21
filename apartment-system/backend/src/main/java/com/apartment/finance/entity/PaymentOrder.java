package com.apartment.finance.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付订单（payment_order，D25）：request_key 唯一，保证重复点击不会重复下单。
 */
@Data
public class PaymentOrder {

    private Long id;

    private String orderNo;

    private Long billId;

    private Long ownerId;

    private BigDecimal amount;

    /** MOCK / OFFLINE 收款均记为 MOCK 渠道，缴费方式在流水上区分 */
    private String channel;

    /** CREATED / PAID / FAILED / CLOSED */
    private String orderStatus;

    private String requestKey;

    private LocalDateTime paidAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
