package com.apartment.account.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 住户档案（resident_profile，D2）
 */
@Data
public class ResidentProfile {

    private Long id;
    private Long ownerId;
    private String realName;
    private String phone;

    /** 身份核验材料文件标识 */
    private String identityRef;

    /** PENDING / APPROVED / REJECTED */
    private String verifyStatus;

    private LocalDateTime updatedAt;
}
