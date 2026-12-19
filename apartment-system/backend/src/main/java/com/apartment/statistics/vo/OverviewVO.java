package com.apartment.statistics.vo;

import lombok.Data;

/**
 * 统计概况卡片。
 */
@Data
public class OverviewVO {

    private Integer totalRooms;
    private Integer vacantRooms;
    private Integer occupiedRooms;
    private Integer disabledRooms;

    /** 入住率，保留一位小数（百分比） */
    private Double occupancyRate;

    /** 统计区间内的申请数 */
    private Integer applications;

    /** 其中待处理数 */
    private Integer pendingApplications;

    /** 统计区间内新增入住数 */
    private Integer checkInCount;

    /** 统计区间内办结退房数 */
    private Integer checkOutCount;
}
