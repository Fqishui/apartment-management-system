package com.apartment.statistics.vo;

import lombok.Data;

@Data
public class BuildingStatVO {

    private String buildingName;
    private Integer totalRooms;
    private Integer occupiedRooms;
    private Double occupancyRate;
}
