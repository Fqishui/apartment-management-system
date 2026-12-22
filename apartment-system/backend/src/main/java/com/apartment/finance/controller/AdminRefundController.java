package com.apartment.finance.controller;

import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.service.RefundService;
import com.apartment.finance.vo.RefundVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：退款申请只读查询。
 * /api/admin/** 由拦截器统一校验 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/admin/finance/refunds")
public class AdminRefundController {

    private final RefundService refundService;

    public AdminRefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @GetMapping
    public Result<PageResult<RefundVO>> page(@RequestParam(required = false) String status,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(refundService.adminPage(status, keyword, pageNum, pageSize));
    }
}
