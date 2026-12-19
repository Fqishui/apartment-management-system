package com.apartment.account.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AuditRequest {

    @NotNull(message = "请选择审核结果")
    private Boolean approved;

    @Size(max = 255, message = "审核意见过长")
    private String opinion;
}
