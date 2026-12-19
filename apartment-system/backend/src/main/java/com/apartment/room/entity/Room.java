package com.apartment.room.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 房间信息（room，D4）
 */
@Data
public class Room {

    private Long id;
    private Long buildingId;
    private String roomNumber;
    private String layoutDesc;

    /** VACANT / OCCUPIED / DISABLED，由入住退房业务更新 */
    private String useStatus;

    private String publicDesc;
    private LocalDateTime updatedAt;
}
