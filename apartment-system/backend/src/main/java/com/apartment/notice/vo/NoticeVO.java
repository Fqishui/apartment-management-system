package com.apartment.notice.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoticeVO {

    private Long id;
    private String title;
    private String content;
    private String noticeStatus;
    private String publisherName;
    private LocalDateTime publishAt;
    private LocalDateTime effectiveAt;
    private LocalDateTime expireAt;

    /** 业主视角：1 已读 / 0 未读 */
    private Integer readFlag;
}
