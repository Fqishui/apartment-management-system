package com.apartment.log.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台操作日志查询行。
 */
@Data
public class OperationLogVO {

    private Long id;
    private Long adminId;
    /** 操作人显示名称与角色，便于区分管理员与运营人员 */
    private String operatorName;
    private String operatorRole;
    private String bizModule;
    private String actionName;
    private Long bizId;
    private String processResult;
    private LocalDateTime operatedAt;
}
