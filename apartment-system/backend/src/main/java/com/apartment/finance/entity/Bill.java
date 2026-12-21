package com.apartment.finance.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 账单（bill，D24）：同一房间同一费用类型同一所属期只允许一张。
 */
@Data
public class Bill {

    private Long id;

    private String billNo;

    private Long ownerId;

    private Long roomId;

    /** 来源入住记录，手工补单时为空 */
    private Long stayId;

    private String feeType;

    private Long feeRuleId;

    /** 费用所属期，格式 yyyy-MM */
    private String period;

    private BigDecimal amount;

    private LocalDate dueDate;

    /** PENDING / PAID / CANCELLED */
    private String billStatus;

    /** AUTO / MANUAL */
    private String source;

    private String remark;

    private Long createdBy;

    private LocalDateTime paidAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
