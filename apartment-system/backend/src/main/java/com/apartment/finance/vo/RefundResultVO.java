package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款审批通过后的结果：退款凭证编号、退款时间与金额。
 */
@Data
public class RefundResultVO {

    private String refundNo;
    private LocalDateTime refundedAt;
    private BigDecimal amount;
}
