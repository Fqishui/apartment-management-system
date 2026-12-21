package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 管理端收费概况。
 */
@Data
public class FinanceOverviewVO {

    /** 总应收（不含已作废账单） */
    private BigDecimal totalReceivable;

    /** 实收（已缴账单金额合计，不含退款中与已退款） */
    private BigDecimal totalReceived;

    private Long pendingCount;
    private BigDecimal pendingAmount;

    private Long overdueCount;
    private BigDecimal overdueAmount;

    /** 本月实收 */
    private BigDecimal monthReceived;

    /** 已退款金额（已退款的账单金额合计） */
    private BigDecimal refundedAmount;

    /** 已退款账单笔数 */
    private Long refundedCount;
}
