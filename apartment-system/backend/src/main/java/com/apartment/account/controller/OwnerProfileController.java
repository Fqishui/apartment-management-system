package com.apartment.account.controller;

import com.apartment.account.dto.PasswordChangeRequest;
import com.apartment.account.dto.ProfileUpdateRequest;
import com.apartment.account.service.AccountService;
import com.apartment.account.vo.ProfileVO;
import com.apartment.auth.AuthContext;
import com.apartment.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 业主端个人信息：账号一律取自令牌，不接受前端传入的账号编号。
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerProfileController {

    private final AccountService accountService;

    public OwnerProfileController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/profile")
    public Result<ProfileVO> profile() {
        return Result.ok(accountService.getProfile(AuthContext.require().getId()));
    }

    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        accountService.updateProfile(AuthContext.require().getId(), request);
        return Result.ok();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        accountService.changePassword(AuthContext.require().getId(), request);
        return Result.ok();
    }
}
