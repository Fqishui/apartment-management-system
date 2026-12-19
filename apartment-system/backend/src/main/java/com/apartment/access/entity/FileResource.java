package com.apartment.access.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文件资源（file_resource）：凭证、身份材料、导出报表统一登记。
 */
@Data
public class FileResource {

    private Long id;
    private String fileKey;
    private Long ownerId;

    /** IDENTITY / AVATAR / VOUCHER / REPORT */
    private String filePurpose;

    private String originalName;
    private String storagePath;

    /** VALID / INVALID */
    private String fileStatus;

    private LocalDateTime createdAt;
}
