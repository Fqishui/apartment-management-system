package com.apartment.system.controller;

import com.apartment.common.Result;
import com.apartment.system.service.SystemOverviewService;
import com.apartment.system.vo.SystemOverviewVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：全局工作台系统概览。
 * /api/admin/** 由拦截器统一校验 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/admin/overview")
public class AdminOverviewController {

    private final SystemOverviewService systemOverviewService;

    public AdminOverviewController(SystemOverviewService systemOverviewService) {
        this.systemOverviewService = systemOverviewService;
    }

    @GetMapping
    public Result<SystemOverviewVO> overview() {
        return Result.ok(systemOverviewService.overview());
    }
}
