package com.apartment.resident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VisitorApplyRequest {

    @NotNull(message = "请选择关联的入住记录")
    private Long stayId;

    @NotBlank(message = "访客姓名不能为空")
    @Size(max = 50, message = "访客姓名过长")
    private String visitorName;

    @NotBlank(message = "访客电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请填写正确的手机号")
    private String visitorPhone;

    /** yyyy-MM-dd HH:mm:ss */
    @NotBlank(message = "请填写预计到访时间")
    private String expectedArriveAt;

    @Size(max = 255, message = "访问理由过长")
    private String visitReason;
}
