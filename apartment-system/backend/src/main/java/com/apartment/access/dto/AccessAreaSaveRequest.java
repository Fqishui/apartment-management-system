package com.apartment.access.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AccessAreaSaveRequest {

    @NotBlank(message = "区域编码不能为空")
    @Size(max = 32, message = "区域编码过长")
    private String areaCode;

    @NotBlank(message = "区域名称不能为空")
    @Size(max = 64, message = "区域名称过长")
    private String areaName;

    @NotNull(message = "请选择所属楼宇")
    private Long buildingId;

    @Pattern(regexp = "ENABLED|DISABLED", message = "区域状态只能是 ENABLED 或 DISABLED")
    private String areaStatus;
}
