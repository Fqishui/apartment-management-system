package com.apartment.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RefundApplyRequest {

    /** 退款原因 */
    @NotBlank(message = "退款原因不能为空")
    @Size(max = 255, message = "退款原因过长")
    private String reason;

    /** 前端生成的幂等键，为空时由服务端生成 */
    @Size(max = 64, message = "请求标识过长")
    private String requestKey;
}
