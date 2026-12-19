package com.apartment.account.vo;

import lombok.Data;

@Data
public class ProfileVO {

    private Long accountId;
    private String username;
    private String displayName;
    private String role;
    private String auditStatus;
    private String accountStatus;
    private String realName;
    private String phone;
    private String verifyStatus;
    private String avatarPath;
}
