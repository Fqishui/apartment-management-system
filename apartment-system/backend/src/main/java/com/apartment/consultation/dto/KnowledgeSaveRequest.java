package com.apartment.consultation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class KnowledgeSaveRequest {

    @NotNull(message = "请选择知识分类")
    private Long categoryId;

    @NotBlank(message = "标准问题不能为空")
    @Size(max = 120, message = "标准问题过长")
    private String standardQuestion;

    @NotBlank(message = "检索关键词不能为空")
    @Size(max = 255, message = "检索关键词过长")
    private String keywords;

    @NotBlank(message = "答复内容不能为空")
    private String answerText;

    @Pattern(regexp = "COMMON|ROOM|APPLICATION", message = "适用范围只能是 COMMON、ROOM 或 APPLICATION")
    private String applyScope;

    @Pattern(regexp = "ENABLED|DISABLED", message = "有效状态只能是 ENABLED 或 DISABLED")
    private String validStatus;
}
