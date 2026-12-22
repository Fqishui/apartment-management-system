package com.apartment.finance.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.finance.dto.BillGenerateRequest;
import com.apartment.finance.dto.BillManualRequest;
import com.apartment.finance.service.BillService;
import com.apartment.finance.vo.BillVO;
import com.apartment.finance.vo.GenerateResultVO;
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
 * 物业端：批量开单、手工补单、账单查询与作废。
 */
@RestController
@RequestMapping("/api/operator/bills")
public class OperatorBillController {

    private final BillService billService;

    public OperatorBillController(BillService billService) {
        this.billService = billService;
    }

    @PostMapping("/generate")
    public Result<GenerateResultVO> generate(@Valid @RequestBody BillGenerateRequest request) {
        return Result.ok(billService.generate(AuthContext.require().getId(), request));
    }

    @GetMapping
    public Result<PageResult<BillVO>> page(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) String feeType,
                                           @RequestParam(required = false) String period,
                                           @RequestParam(defaultValue = "1") int pageNum,
                                           @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(billService.operatorPage(keyword, status, feeType, period, pageNum, pageSize));
    }

    @PostMapping
    public Result<Long> createManual(@Valid @RequestBody BillManualRequest request) {
        return Result.ok(billService.createManual(AuthContext.require().getId(), request));
    }

    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String remark) {
        billService.cancel(AuthContext.require().getId(), id, remark);
        return Result.ok();
    }
}
