package com.apartment.resident.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 车辆登记（vehicle_registration，D10）。
 */
@Data
public class VehicleRegistration {

    private Long id;
    private Long ownerId;
    private Long stayId;
    private String plateNumber;
    private String vehicleType;
    private LocalDateTime entryAt;

    /** SUBMITTED / CONFIRMED / CANCELLED */
    private String recordStatus;

    private LocalDateTime createdAt;

    private String ownerName;
    private String buildingName;
    private String roomNumber;
}
