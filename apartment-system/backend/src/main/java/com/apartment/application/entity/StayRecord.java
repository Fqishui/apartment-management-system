package com.apartment.application.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入住记录（stay_record，D7）：业主与房间已经形成的居住关系。
 */
@Data
public class StayRecord {

    private Long id;
    private Long checkinApplicationId;
    private Long ownerId;
    private Long roomId;
    private LocalDateTime actualCheckinAt;
    private LocalDateTime actualCheckoutAt;

    /** ACTIVE / CLOSED */
    private String stayStatus;
}
