package com.apartment.finance.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.dto.BillPayRequest;
import com.apartment.finance.dto.RefundApplyRequest;
import com.apartment.finance.service.BillService;
import com.apartment.finance.service.PaymentService;
import com.apartment.finance.service.RefundService;
import com.apartment.finance.vo.BillSummaryVO;
import com.apartment.finance.vo.BillVO;
import com.apartment.finance.vo.PaymentOrderVO;
import com.apartment.finance.vo.RefundApplyResultVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 业主端：账单查询、发起支付与申请退款。业主编号一律取自令牌。
 */
@RestController
@RequestMapping("/api/owner/bills")
public class OwnerBillController {

    private final BillService billService;
    private final PaymentService paymentService;
    private final RefundService refundService;

    public OwnerBillController(BillService billService, PaymentService paymentService,
                               RefundService refundService) {
        this.billService = billService;
        this.paymentService = paymentService;
        this.refundService = refundService;
    }

    @GetMapping
    public Result<PageResult<BillVO>> page(@RequestParam(required = false) String status,
                                           @RequestParam(required = false) String feeType,
                                           @RequestParam(defaultValue = "1") int pageNum,
                                           @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(billService.ownerPage(AuthContext.require().getId(), status, feeType, pageNum, pageSize));
    }

    @GetMapping("/summary")
    public Result<BillSummaryVO> summary() {
        return Result.ok(billService.ownerSummary(AuthContext.require().getId()));
    }

    @GetMapping("/{id}")
    public Result<BillVO> detail(@PathVariable Long id) {
        return Result.ok(billService.ownerDetail(AuthContext.require().getId(), id));
    }

    @PostMapping("/{id}/pay")
    public Result<PaymentOrderVO> pay(@PathVariable Long id,
                                      @RequestBody(required = false) BillPayRequest request) {
        String requestKey = request == null ? null : request.getRequestKey();
        String terminal = request == null || request.getTerminal() == null ? "PC" : request.getTerminal();
        return Result.ok(paymentService.pay(AuthContext.require().getId(), id, requestKey, terminal));
    }

    /**
     * 整单退款申请：仅已缴清的账单可申请，相同 requestKey 重复提交复用已有申请。
     */
    @PostMapping("/{id}/refund-request")
    public Result<RefundApplyResultVO> refundRequest(@PathVariable Long id,
                                                     @Valid @RequestBody RefundApplyRequest request) {
        return Result.ok(refundService.apply(AuthContext.require().getId(), id, request));
    }
}
