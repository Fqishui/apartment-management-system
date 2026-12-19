package com.apartment.access.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AccessPermissionVO {

    private Long id;
    private Long stayId;
    private Long ownerId;
    private String ownerName;
    private String buildingName;
    private String roomNumber;
    private String accessScope;
    private String areaName;
    private LocalDateTime effectiveAt;
    private LocalDateTime expireAt;
    private String permissionStatus;
}
