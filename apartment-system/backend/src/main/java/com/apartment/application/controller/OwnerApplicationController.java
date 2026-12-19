package com.apartment.application.controller;

import com.apartment.application.dto.CheckInApplyRequest;
import com.apartment.application.dto.CheckOutApplyRequest;
import com.apartment.application.service.ApplicationService;
import com.apartment.application.vo.ApplicationVO;
import com.apartment.application.vo.ProgressVO;
import com.apartment.application.vo.StayVO;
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

import java.util.List;

/**
 * 业主端：入住 / 退房申请与进度查询。业主编号一律取自令牌。
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerApplicationController {

    private final ApplicationService applicationService;

    public OwnerApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/applications/check-in")
    public Result<Long> submitCheckIn(@Valid @RequestBody CheckInApplyRequest request) {
        return Result.ok(applicationService.submitCheckIn(AuthContext.require().getId(), request));
    }

    @PostMapping("/applications/check-out")
    public Result<Long> submitCheckOut(@Valid @RequestBody CheckOutApplyRequest request) {
        return Result.ok(applicationService.submitCheckOut(AuthContext.require().getId(), request));
    }

    @GetMapping("/applications")
    public Result<PageResult<ApplicationVO>> page(@RequestParam(required = false) String applicationStatus,
                                                  @RequestParam(required = false) String applicationType,
                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                  @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(applicationService.ownerPage(AuthContext.require().getId(),
                applicationStatus, applicationType, pageNum, pageSize));
    }

    @GetMapping("/applications/{id}/progress")
    public Result<ProgressVO> progress(@PathVariable Long id) {
        return Result.ok(applicationService.progress(AuthContext.require().getId(), id, false));
    }

    @GetMapping("/stays")
    public Result<List<StayVO>> stays(@RequestParam(required = false) String stayStatus) {
        return Result.ok(applicationService.ownerStays(AuthContext.require().getId(), stayStatus));
    }
}
