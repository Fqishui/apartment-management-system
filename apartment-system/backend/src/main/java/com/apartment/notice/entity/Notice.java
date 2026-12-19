package com.apartment.notice.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公告信息（notice，D11）
 */
@Data
public class Notice {

    private Long id;
    private String title;
    private String content;
    private Long publisherId;

    /** DRAFT / PUBLISHED / DISABLED */
    private String noticeStatus;

    private LocalDateTime publishAt;
    private LocalDateTime effectiveAt;
    private LocalDateTime expireAt;
    private LocalDateTime updatedAt;
}
