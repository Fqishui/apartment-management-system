package com.apartment.finance.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 收费标准（fee_rule，D23）
 */
@Data
public class FeeRule {

    private Long id;

    /** RENT / PROPERTY / WATER / ELECTRIC / PARKING */
    private String feeType;

    private String name;

    /** GLOBAL / BUILDING / ROOM */
    private String scopeType;

    private Long buildingId;

    private Long roomId;

    /** 单价：按面积计费时为元/㎡ */
    private BigDecimal unitPrice;

    /** FIXED / BY_AREA */
    private String calcMode;

    private Boolean enabled;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
