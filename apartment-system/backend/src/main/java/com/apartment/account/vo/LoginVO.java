package com.apartment.account.vo;

import lombok.Data;

@Data
public class LoginVO {

    private String token;
    private Long accountId;
    private String username;
    private String displayName;
    private String role;
    private String auditStatus;

    /** 审核未通过时前端可据此提示“可登录但暂不能办理入住” */
    private String auditTip;
}
