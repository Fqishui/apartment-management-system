package com.apartment.consultation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AskRequest {

    private Long sessionId;

    @NotBlank(message = "请输入咨询内容")
    @Size(max = 500, message = "咨询内容不能超过 500 字")
    private String question;
}
