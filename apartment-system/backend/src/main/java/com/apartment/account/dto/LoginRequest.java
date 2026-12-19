package com.apartment.account.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    /** 登录入口：ADMIN 表示电脑端后台，OWNER 表示手机端；为空则不校验 */
    private String role;
}
