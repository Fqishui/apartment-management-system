package com.apartment.application.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StayVO {

    private Long id;
    private Long roomId;
    private String buildingName;
    private String roomNumber;
    private LocalDateTime actualCheckinAt;
    private LocalDateTime actualCheckoutAt;
    private String stayStatus;
    private String voucherStatus;
    private String voucherCode;
}
