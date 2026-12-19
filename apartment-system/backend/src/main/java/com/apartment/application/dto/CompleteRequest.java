package com.apartment.application.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 入住确认 / 退房办结的办结意见。
 */
@Data
public class CompleteRequest {

    @Size(max = 255, message = "办结意见过长")
    private String opinion;
}
