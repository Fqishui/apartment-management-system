package com.apartment.account.controller;

import com.apartment.account.dto.AuditRequest;
import com.apartment.account.service.AccountService;
import com.apartment.account.vo.AccountRowVO;
import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户管理：用户审核、启停、删除。
 * /api/admin/** 由拦截器统一校验管理员角色。
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AccountService accountService;

    public AdminUserController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public Result<PageResult<AccountRowVO>> page(@RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) String auditStatus,
                                                 @RequestParam(defaultValue = "1") int pageNum,
                                                 @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(accountService.pageOwners(keyword, auditStatus, pageNum, pageSize));
    }

    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody AuditRequest request) {
        accountService.audit(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam boolean enabled) {
        accountService.changeAccountStatus(AuthContext.require().getId(), id, enabled);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        accountService.removeAccount(AuthContext.require().getId(), id);
        return Result.ok();
    }
}
