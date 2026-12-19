package com.apartment.notice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class NoticeSaveRequest {

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 120, message = "公告标题过长")
    private String title;

    @NotBlank(message = "公告正文不能为空")
    private String content;

    /** yyyy-MM-dd HH:mm:ss，为空表示立即生效 */
    private String effectiveAt;

    /** yyyy-MM-dd HH:mm:ss，为空表示长期有效 */
    private String expireAt;

    /** 保存后是否直接发布 */
    private Boolean publish;
}
