package com.apartment.finance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class FeeRuleSaveRequest {

    @NotBlank(message = "费用类型不能为空")
    private String feeType;

    @NotBlank(message = "规则名称不能为空")
    @Size(max = 64, message = "规则名称过长")
    private String name;

    /** GLOBAL / BUILDING / ROOM */
    @NotBlank(message = "适用范围不能为空")
    private String scopeType;

    private Long buildingId;

    private Long roomId;

    @NotNull(message = "单价不能为空")
    @DecimalMin(value = "0.00", message = "单价不能为负数")
    private BigDecimal unitPrice;

    /** FIXED / BY_AREA，为空按 FIXED 处理 */
    private String calcMode;

    /** 是否启用，为空按启用处理 */
    private Boolean enabled;

    @Size(max = 255, message = "备注过长")
    private String remark;
}
