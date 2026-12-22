package com.apartment.finance.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.service.PaymentService;
import com.apartment.finance.vo.PaymentRecordVO;
import com.apartment.finance.vo.PaymentResultVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 业主端：模拟支付确认、缴费记录与缴费凭证。
 */
@RestController
@RequestMapping("/api/owner/payments")
public class OwnerPaymentController {

    private final PaymentService paymentService;

    public OwnerPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{orderNo}/confirm")
    public Result<PaymentResultVO> confirm(@PathVariable String orderNo) {
        return Result.ok(paymentService.confirm(AuthContext.require().getId(), orderNo));
    }

    @GetMapping
    public Result<PageResult<PaymentRecordVO>> page(@RequestParam(defaultValue = "1") int pageNum,
                                                    @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(paymentService.ownerPage(AuthContext.require().getId(), pageNum, pageSize));
    }

    @GetMapping("/{recordNo}")
    public Result<PaymentRecordVO> receipt(@PathVariable String recordNo) {
        return Result.ok(paymentService.receipt(AuthContext.require().getId(), recordNo));
    }
}
