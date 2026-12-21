package com.apartment.application.controller;

import com.apartment.application.dto.CompleteRequest;
import com.apartment.application.dto.ReviewRequest;
import com.apartment.application.service.ApplicationService;
import com.apartment.application.vo.ApplicationVO;
import com.apartment.application.vo.ProgressVO;
import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 运营端：申请列表、审批、确认入住、退房办结。
 * 审核与办结分设入口，业主提交后不能一句话直接办结。
 */
@RestController
@RequestMapping("/api/operator/applications")
public class OperatorApplicationController {

    private final ApplicationService applicationService;

    public OperatorApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public Result<PageResult<ApplicationVO>> page(@RequestParam(required = false) String applicationStatus,
                                                  @RequestParam(required = false) String applicationType,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                  @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(applicationService.adminPage(applicationStatus, applicationType, keyword, pageNum, pageSize));
    }

    @GetMapping("/{id}/progress")
    public Result<ProgressVO> progress(@PathVariable Long id) {
        return Result.ok(applicationService.progress(AuthContext.require().getId(), id, true));
    }

    @PostMapping("/{id}/review")
    public Result<Void> review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        applicationService.review(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @PostMapping("/{id}/confirm-check-in")
    public Result<Long> confirmCheckIn(@PathVariable Long id,
                                       @RequestBody(required = false) CompleteRequest request) {
        String opinion = request == null ? null : request.getOpinion();
        return Result.ok(applicationService.confirmCheckIn(AuthContext.require().getId(), id, opinion));
    }

    @PostMapping("/{id}/complete-check-out")
    public Result<Void> completeCheckOut(@PathVariable Long id,
                                         @RequestBody(required = false) CompleteRequest request) {
        String opinion = request == null ? null : request.getOpinion();
        applicationService.completeCheckOut(AuthContext.require().getId(), id, opinion);
        return Result.ok();
    }
}
