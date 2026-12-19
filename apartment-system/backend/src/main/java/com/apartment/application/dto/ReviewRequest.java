package com.apartment.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReviewRequest {

    @NotNull(message = "请选择审批结果")
    private Boolean approved;

    @Size(max = 255, message = "处理意见过长")
    private String opinion;
}
