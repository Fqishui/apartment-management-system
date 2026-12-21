package com.apartment.account.controller;

import com.apartment.account.dto.OperatorCreateRequest;
import com.apartment.account.service.AccountService;
import com.apartment.account.vo.AccountRowVO;
import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：组织与账号管理。
 * 管理员可查看全部三类角色账号，创建公寓运营人员账号，并启用 / 停用非管理员账号。
 * /api/admin/** 由拦截器统一校验 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/admin/accounts")
public class AdminOperatorController {

    private final AccountService accountService;

    public AdminOperatorController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public Result<PageResult<AccountRowVO>> page(@RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String role,
                                                @RequestParam(required = false) String auditStatus,
                                                @RequestParam(required = false) String accountStatus,
                                                @RequestParam(defaultValue = "1") int pageNum,
                                                @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(accountService.pageAccounts(keyword, role, auditStatus, accountStatus, pageNum, pageSize));
    }

    @PostMapping
    public Result<Long> createOperator(@Valid @RequestBody OperatorCreateRequest request) {
        return Result.ok(accountService.createOperator(AuthContext.require().getId(), request));
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam boolean enabled) {
        accountService.changeAccountStatus(AuthContext.require().getId(), id, enabled);
        return Result.ok();
    }
}
