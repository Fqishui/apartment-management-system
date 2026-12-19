package com.apartment.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RoomSaveRequest {

    @NotNull(message = "请选择所属楼宇")
    private Long buildingId;

    @NotBlank(message = "房间号不能为空")
    @Size(max = 32, message = "房间号过长")
    private String roomNumber;

    @Size(max = 64, message = "户型说明过长")
    private String layoutDesc;

    @Size(max = 255, message = "房源说明过长")
    private String publicDesc;
}
