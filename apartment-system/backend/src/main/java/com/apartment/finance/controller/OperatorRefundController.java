package com.apartment.finance.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.service.RefundService;
import com.apartment.finance.vo.RefundResultVO;
import com.apartment.finance.vo.RefundVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 物业端：退款申请查询与审批。
 */
@RestController
@RequestMapping("/api/operator/refunds")
public class OperatorRefundController {

    private final RefundService refundService;

    public OperatorRefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @GetMapping
    public Result<PageResult<RefundVO>> page(@RequestParam(required = false) String status,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(refundService.operatorPage(status, keyword, pageNum, pageSize));
    }

    @PostMapping("/{id}/approve")
    public Result<RefundResultVO> approve(@PathVariable Long id) {
        return Result.ok(refundService.approve(AuthContext.require().getId(), id));
    }

    @PostMapping("/{id}/reject")
    public Result<Boolean> reject(@PathVariable Long id, @RequestParam(required = false) String remark) {
        return Result.ok(refundService.reject(AuthContext.require().getId(), id, remark));
    }
}
