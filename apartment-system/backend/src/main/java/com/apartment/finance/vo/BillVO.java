package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 账单视图：业主端与物业端共用，物业端额外带出业主姓名。
 */
@Data
public class BillVO {

    private Long id;
    private String billNo;

    private Long ownerId;
    private String ownerName;

    private String feeType;
    /** 费用类型中文名称 */
    private String feeTypeName;

    /** 费用所属期 yyyy-MM */
    private String period;

    private BigDecimal amount;
    private LocalDate dueDate;

    /** PENDING / PAID / REFUNDING / REFUNDED / CANCELLED */
    private String billStatus;

    /** 待缴且已过截止日期 */
    private Boolean overdue;

    private Long roomId;
    private Long stayId;
    private Long feeRuleId;
    private String buildingName;
    private String roomNumber;

    /** AUTO / MANUAL */
    private String source;

    private String remark;
    private LocalDateTime paidAt;
    /** 退款完成时间，未退款为空 */
    private LocalDateTime refundedAt;
    private LocalDateTime createdAt;
}
