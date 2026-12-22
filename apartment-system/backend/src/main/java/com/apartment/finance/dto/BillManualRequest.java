package com.apartment.finance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BillManualRequest {

    @NotNull(message = "业主不能为空")
    private Long ownerId;

    @NotNull(message = "房间不能为空")
    private Long roomId;

    @NotBlank(message = "费用类型不能为空")
    private String feeType;

    @NotBlank(message = "费用所属期不能为空")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "费用所属期格式应为 yyyy-MM")
    private String period;

    @NotNull(message = "应缴金额不能为空")
    @DecimalMin(value = "0.01", message = "应缴金额必须大于 0")
    private BigDecimal amount;

    /** 缴费截止日期 yyyy-MM-dd */
    @NotBlank(message = "缴费截止日期不能为空")
    private String dueDate;

    @Size(max = 255, message = "备注过长")
    private String remark;
}
