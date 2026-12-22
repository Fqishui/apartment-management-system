package com.apartment.finance.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.service.RefundService;
import com.apartment.finance.vo.RefundVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 业主端：退款申请记录查询。业主编号一律取自令牌，只能看到自己的申请。
 */
@RestController
@RequestMapping("/api/owner/refunds")
public class OwnerRefundController {

    private final RefundService refundService;

    public OwnerRefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @GetMapping
    public Result<PageResult<RefundVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(refundService.ownerPage(AuthContext.require().getId(), pageNum, pageSize));
    }
}
