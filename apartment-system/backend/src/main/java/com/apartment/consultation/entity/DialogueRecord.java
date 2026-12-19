package com.apartment.consultation.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话记录（dialogue_record，D13）
 */
@Data
public class DialogueRecord {

    private Long id;
    private Long sessionId;
    private Long ownerId;
    private String questionText;
    private String answerText;

    /** 依据标识，如 ["knowledge:12"] */
    private String sourceRefs;

    /** ANSWERED / NO_MATCH */
    private String processResult;

    private LocalDateTime dialogueAt;

    /** 管理端查看未命中问题时展示业主名称 */
    private String ownerName;
}
