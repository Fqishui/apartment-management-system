package com.apartment.room.vo;

import lombok.Data;

@Data
public class RoomVO {

    private Long id;
    private Long buildingId;
    private String buildingName;
    private String roomNumber;
    private String layoutDesc;
    private String useStatus;
    private String publicDesc;
}
