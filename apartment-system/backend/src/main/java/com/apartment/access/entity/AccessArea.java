package com.apartment.access.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 门禁区域（access_area）：为授权提供可核验的范围。
 */
@Data
public class AccessArea {

    private Long id;
    private String areaCode;
    private String areaName;
    private Long buildingId;

    /** ENABLED / DISABLED */
    private String areaStatus;

    private LocalDateTime createdAt;
}
