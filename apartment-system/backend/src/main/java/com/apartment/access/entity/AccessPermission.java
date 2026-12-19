package com.apartment.access.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 门禁权限（access_permission，D8）。
 * 有效 = 入住仍有效 + 权限状态为 VALID + 当前时间在授权区间内。
 */
@Data
public class AccessPermission {

    private Long id;
    private Long stayId;
    private Long ownerId;

    /** 授权区域编码，PENDING 阶段为空串 */
    private String accessScope;

    private LocalDateTime effectiveAt;
    private LocalDateTime expireAt;

    /** PENDING / VALID / INVALID */
    private String permissionStatus;

    private LocalDateTime updatedAt;
}
