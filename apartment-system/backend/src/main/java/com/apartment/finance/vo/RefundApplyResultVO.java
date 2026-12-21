package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 业主提交退款申请后的结果。
 */
@Data
public class RefundApplyResultVO {

    private String requestNo;
    private String requestStatus;
    private BigDecimal amount;
    private LocalDateTime appliedAt;
}
