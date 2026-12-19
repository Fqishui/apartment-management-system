package com.apartment.room.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 楼宇信息（building，D3）
 */
@Data
public class Building {

    private Long id;
    private String buildingCode;
    private String buildingName;
    private String addressDesc;

    /** ENABLED / DISABLED */
    private String buildingStatus;

    private LocalDateTime createdAt;
}
