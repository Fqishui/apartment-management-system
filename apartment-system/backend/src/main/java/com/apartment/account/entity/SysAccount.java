package com.apartment.account.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号信息（sys_account，D1）
 */
@Data
public class SysAccount {

    private Long id;
    private String username;

    /** 口令摘要，禁止直接返回前端 */
    @JsonIgnore
    private String passwordHash;

    /** ADMIN / OWNER */
    private String role;

    /** PENDING / APPROVED / REJECTED */
    private String auditStatus;

    /** ENABLED / DISABLED */
    private String accountStatus;

    private String displayName;
    private String avatarPath;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
