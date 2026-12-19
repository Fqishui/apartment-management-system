package com.apartment.access.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入住凭证（checkin_voucher）：确认入住后签发，退房办结后作废。
 */
@Data
public class CheckinVoucher {

    private Long id;
    private Long stayId;
    private String voucherCode;
    private String fileKey;
    private LocalDateTime issuedAt;

    /** VALID / INVALID */
    private String voucherStatus;

    private LocalDateTime expireAt;
}
