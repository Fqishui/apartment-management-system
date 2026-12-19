package com.apartment.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CheckInApplyRequest {

    @NotNull(message = "请选择要申请的房间")
    private Long roomId;

    @Size(max = 255, message = "申请说明过长")
    private String remark;

    /** 前端生成的请求标识，重复提交时返回原申请 */
    @NotBlank(message = "缺少请求标识")
    @Size(max = 64, message = "请求标识过长")
    private String requestKey;
}
