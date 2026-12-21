package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付确认 / 线下收款成功后的结果。
 */
@Data
public class PaymentResultVO {

    private String recordNo;
    private LocalDateTime paidAt;
    private BigDecimal amount;
}
