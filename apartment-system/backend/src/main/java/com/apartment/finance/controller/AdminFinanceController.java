package com.apartment.finance.controller;

import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.service.BillService;
import com.apartment.finance.service.PaymentService;
import com.apartment.finance.vo.BillVO;
import com.apartment.finance.vo.FinanceOverviewVO;
import com.apartment.finance.vo.PaymentRecordVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：收费概况与账单 / 流水只读查询。
 * /api/admin/** 由拦截器统一校验 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/admin/finance")
public class AdminFinanceController {

    private final BillService billService;
    private final PaymentService paymentService;

    public AdminFinanceController(BillService billService, PaymentService paymentService) {
        this.billService = billService;
        this.paymentService = paymentService;
    }

    @GetMapping("/overview")
    public Result<FinanceOverviewVO> overview() {
        return Result.ok(billService.adminOverview());
    }

    @GetMapping("/bills")
    public Result<PageResult<BillVO>> bills(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String status,
                                            @RequestParam(required = false) String feeType,
                                            @RequestParam(required = false) String period,
                                            @RequestParam(defaultValue = "1") int pageNum,
                                            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(billService.adminPage(keyword, status, feeType, period, pageNum, pageSize));
    }

    @GetMapping("/payments")
    public Result<PageResult<PaymentRecordVO>> payments(@RequestParam(required = false) String keyword,
                                                        @RequestParam(defaultValue = "1") int pageNum,
                                                        @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(paymentService.operatorPage(keyword, pageNum, pageSize));
    }
}
