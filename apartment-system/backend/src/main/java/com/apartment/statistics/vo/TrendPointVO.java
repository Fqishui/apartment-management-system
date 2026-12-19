package com.apartment.statistics.vo;

import lombok.Data;

/**
 * 申请趋势点：按提交日期汇总。
 */
@Data
public class TrendPointVO {

    private String statDate;
    private Integer submitted;
    private Integer approved;
    private Integer completed;
}
