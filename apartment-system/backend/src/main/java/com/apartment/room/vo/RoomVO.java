package com.apartment.room.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class RoomVO {

    private Long id;
    private Long buildingId;
    private String buildingName;
    private String roomNumber;
    private String layoutDesc;
    /** 建筑面积（平方米），收费模块引入，可能为空 */
    private BigDecimal area;
    /** 月租金，收费模块引入，可能为空 */
    private BigDecimal monthlyRent;
    private String useStatus;
    private String publicDesc;
}
