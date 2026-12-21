package com.apartment.log.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录日志查询行：只保留登录标识与结果，不含任何口令信息。
 */
@Data
public class LoginLogVO {

    private Long id;
    private Long accountId;
    private String loginIdentifier;
    /** 账号显示名称，账号已删除时为空 */
    private String displayName;
    private String role;
    private String loginResult;
    private String failReasonCode;
    private LocalDateTime loginAt;
}
