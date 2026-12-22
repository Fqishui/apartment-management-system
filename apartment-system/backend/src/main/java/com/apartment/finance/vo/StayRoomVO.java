package com.apartment.finance.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 在住房间计费要素：批量开单时按此取租金、面积与规则匹配所需的楼宇/房间编号。
 * room 表的 area、monthly_rent 未并入既有 Room 实体，这里按需取用，避免改动其他模块。
 */
@Data
public class StayRoomVO {

    private Long stayId;
    private Long ownerId;
    private Long roomId;
    private Long buildingId;
    private String buildingName;
    private String roomNumber;
    private BigDecimal area;
    private BigDecimal monthlyRent;
}
