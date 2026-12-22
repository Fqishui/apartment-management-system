package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 缴费流水视图：列表与缴费凭证详情共用。
 */
@Data
public class PaymentRecordVO {

    private String recordNo;
    private String orderNo;
    private String billNo;

    private Long ownerId;
    private String ownerName;

    private String feeType;
    private String feeTypeName;
    private String period;

    private BigDecimal amount;

    /** MOCK / OFFLINE */
    private String payMethod;

    private LocalDateTime paidAt;

    /** 支付渠道，凭证页展示用 */
    private String channel;

    /** 账单当前状态，凭证页展示用 */
    private String billStatus;

    private LocalDate dueDate;

    private String buildingName;
    private String roomNumber;

    /** 线下收款的经办人 */
    private String operatorName;

    private String remark;
}
