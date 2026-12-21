package com.apartment.system.vo;

import lombok.Data;

/**
 * 管理端系统概览：账号规模、系统安全与今日活跃度，用于全局工作台首屏。
 */
@Data
public class SystemOverviewVO {

    /** 系统管理员账号数 */
    private Long admins;

    /** 公寓运营人员账号数 */
    private Long operators;

    /** 业主账号数 */
    private Long owners;

    /** 待审核业主账号数 */
    private Long pendingOwners;

    /** 已停用账号数（三类角色合计） */
    private Long disabledAccounts;

    /** 今日登录成功次数 */
    private Long todayLogins;

    /** 今日登录失败次数 */
    private Long todayLoginFailures;

    /** 今日后台操作次数 */
    private Long todayOperations;
}
