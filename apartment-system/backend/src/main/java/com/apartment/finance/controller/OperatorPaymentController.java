package com.apartment.finance.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.service.PaymentService;
import com.apartment.finance.vo.PaymentRecordVO;
import com.apartment.finance.vo.PaymentResultVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 物业端：线下收款登记与缴费流水查询。
 */
@RestController
@RequestMapping("/api/operator/payments")
public class OperatorPaymentController {

    private final PaymentService paymentService;

    public OperatorPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/offline")
    public Result<PaymentResultVO> offline(@RequestParam Long billId,
                                           @RequestParam(required = false) String remark) {
        return Result.ok(paymentService.offline(AuthContext.require().getId(), billId, remark));
    }

    @GetMapping
    public Result<PageResult<PaymentRecordVO>> page(@RequestParam(required = false) String keyword,
                                                    @RequestParam(defaultValue = "1") int pageNum,
                                                    @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(paymentService.operatorPage(keyword, pageNum, pageSize));
    }
}
