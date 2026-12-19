package com.apartment.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CheckOutApplyRequest {

    @NotNull(message = "请选择要退房的入住记录")
    private Long stayId;

    @Size(max = 255, message = "申请说明过长")
    private String remark;

    @NotBlank(message = "缺少请求标识")
    @Size(max = 64, message = "请求标识过长")
    private String requestKey;
}
