package com.apartment.application.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ApplicationVO {

    private Long id;
    private String applicationType;
    private Long ownerId;
    private String ownerName;
    private Long roomId;
    private String buildingName;
    private String roomNumber;
    private Long relatedStayId;
    private String applicationStatus;
    private String remark;
    private LocalDateTime submittedAt;
    private LocalDateTime updatedAt;
}
