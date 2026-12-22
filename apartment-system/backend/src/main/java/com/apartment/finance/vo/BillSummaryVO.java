package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 业主缴费中心概况卡片。
 */
@Data
public class BillSummaryVO {

    private Long pendingCount;
    private BigDecimal pendingAmount;

    private Long overdueCount;
    private BigDecimal overdueAmount;

    /** 本年已缴笔数 */
    private Long paidCount;
    /** 本年已缴金额 */
    private BigDecimal paidAmount;

    /** 最近 5 条账单 */
    private List<BillVO> recentBills;
}
