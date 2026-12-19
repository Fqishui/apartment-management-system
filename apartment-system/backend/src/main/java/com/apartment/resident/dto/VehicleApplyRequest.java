package com.apartment.resident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VehicleApplyRequest {

    @NotNull(message = "请选择关联的入住记录")
    private Long stayId;

    @NotBlank(message = "车牌号不能为空")
    @Pattern(regexp = "^[\\u4e00-\\u9fa5A-Za-z0-9]{5,10}$", message = "请填写正确的车牌号")
    private String plateNumber;

    @Size(max = 32, message = "车辆类型过长")
    private String vehicleType;
}
