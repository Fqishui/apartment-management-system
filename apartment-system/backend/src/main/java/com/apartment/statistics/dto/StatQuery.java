package com.apartment.statistics.dto;

import lombok.Data;

/**
 * 统计查询条件：起止日期用 yyyy-MM-dd。
 */
@Data
public class StatQuery {

    private String startDate;

    private String endDate;
}
