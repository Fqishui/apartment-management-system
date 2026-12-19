package com.apartment.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BuildingSaveRequest {

    @NotBlank(message = "楼宇编码不能为空")
    @Size(max = 32, message = "楼宇编码过长")
    private String buildingCode;

    @NotBlank(message = "楼宇名称不能为空")
    @Size(max = 64, message = "楼宇名称过长")
    private String buildingName;

    @Size(max = 255, message = "地址说明过长")
    private String addressDesc;

    @Pattern(regexp = "ENABLED|DISABLED", message = "楼宇状态只能是 ENABLED 或 DISABLED")
    private String buildingStatus;
}
