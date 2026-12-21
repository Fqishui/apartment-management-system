package com.apartment.finance.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.Result;
import com.apartment.finance.dto.FeeRuleSaveRequest;
import com.apartment.finance.service.FeeRuleService;
import com.apartment.finance.vo.FeeRuleVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 物业端：收费标准维护。
 */
@RestController
@RequestMapping("/api/operator/fee-rules")
public class OperatorFeeRuleController {

    private final FeeRuleService feeRuleService;

    public OperatorFeeRuleController(FeeRuleService feeRuleService) {
        this.feeRuleService = feeRuleService;
    }

    @GetMapping
    public Result<List<FeeRuleVO>> list(@RequestParam(required = false) String feeType) {
        return Result.ok(feeRuleService.list(feeType));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody FeeRuleSaveRequest request) {
        return Result.ok(feeRuleService.create(AuthContext.require().getId(), request));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody FeeRuleSaveRequest request) {
        feeRuleService.update(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam boolean enabled) {
        feeRuleService.changeStatus(AuthContext.require().getId(), id, enabled);
        return Result.ok();
    }
}
