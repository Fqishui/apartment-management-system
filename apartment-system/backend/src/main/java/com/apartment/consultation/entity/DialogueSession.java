package com.apartment.consultation.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 咨询会话（dialogue_session，D13 归组）
 */
@Data
public class DialogueSession {

    private Long id;
    private Long ownerId;
    private String sessionTitle;

    /** ACTIVE / CLOSED */
    private String sessionStatus;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
