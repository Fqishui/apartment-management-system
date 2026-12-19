package com.apartment.account.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台用户管理列表行。
 */
@Data
public class AccountRowVO {

    private Long id;
    private String username;
    private String displayName;
    private String role;
    private String auditStatus;
    private String accountStatus;
    private LocalDateTime createdAt;
    private String realName;
    private String phone;
    private String verifyStatus;
}
