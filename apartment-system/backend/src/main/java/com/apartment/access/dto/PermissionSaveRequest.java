package com.apartment.access.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 门禁授权配置：时间用 yyyy-MM-dd HH:mm:ss 或 ISO 格式字符串传入。
 */
@Data
public class PermissionSaveRequest {

    @NotNull(message = "请选择关联入住记录")
    private Long stayId;

    @NotBlank(message = "请选择授权区域")
    @Size(max = 64, message = "授权区域过长")
    private String accessScope;

    private String effectiveAt;

    private String expireAt;
}
