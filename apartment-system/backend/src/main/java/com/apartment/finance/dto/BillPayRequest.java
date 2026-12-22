package com.apartment.finance.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BillPayRequest {

    /** 前端生成的幂等键，为空时由服务端生成 */
    @Size(max = 64, message = "请求标识过长")
    private String requestKey;
}
