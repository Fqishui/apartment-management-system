package com.apartment.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class BillGenerateRequest {

    /** 费用所属期 yyyy-MM */
    @NotBlank(message = "费用所属期不能为空")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "费用所属期格式应为 yyyy-MM")
    private String period;

    /** 缴费截止日期 yyyy-MM-dd */
    @NotBlank(message = "缴费截止日期不能为空")
    private String dueDate;
}
