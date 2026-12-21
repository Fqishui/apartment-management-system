package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 收费标准视图：带出楼宇名称与房间号，便于列表直接展示适用范围。
 */
@Data
public class FeeRuleVO {

    private Long id;
    private String feeType;
    private String feeTypeName;
    private String name;

    /** GLOBAL / BUILDING / ROOM */
    private String scopeType;

    private Long buildingId;
    private String buildingName;

    private Long roomId;
    private String roomNumber;

    private BigDecimal unitPrice;

    /** FIXED / BY_AREA */
    private String calcMode;

    private Boolean enabled;
    private String remark;
    private LocalDateTime updatedAt;
}
