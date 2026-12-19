package com.apartment.resident.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 访客预约（visitor_reservation，D9）。
 * ownerName / buildingName / roomNumber 为列表展示用的关联字段。
 */
@Data
public class VisitorReservation {

    private Long id;
    private Long ownerId;
    private Long stayId;
    private String visitorName;
    private String visitorPhone;
    private LocalDateTime expectedArriveAt;
    private String visitReason;

    /** SUBMITTED / CONFIRMED / CANCELLED */
    private String recordStatus;

    private LocalDateTime createdAt;

    private String ownerName;
    private String buildingName;
    private String roomNumber;
}
