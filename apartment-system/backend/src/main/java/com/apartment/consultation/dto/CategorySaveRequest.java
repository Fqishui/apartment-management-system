package com.apartment.consultation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategorySaveRequest {

    @NotBlank(message = "分类编码不能为空")
    @Size(max = 32, message = "分类编码过长")
    private String categoryCode;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 64, message = "分类名称过长")
    private String categoryName;

    private Integer displayOrder;
}
