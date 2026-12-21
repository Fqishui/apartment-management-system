package com.apartment.resident.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.resident.entity.VehicleRegistration;
import com.apartment.resident.entity.VisitorReservation;
import com.apartment.resident.service.ResidentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 运营端：访客预约与车辆登记的核对处理。
 */
@RestController
@RequestMapping("/api/operator")
public class OperatorResidentController {

    private final ResidentService residentService;

    public OperatorResidentController(ResidentService residentService) {
        this.residentService = residentService;
    }

    @GetMapping("/visitors")
    public Result<PageResult<VisitorReservation>> visitorPage(@RequestParam(required = false) String recordStatus,
                                                              @RequestParam(required = false) String keyword,
                                                              @RequestParam(defaultValue = "1") int pageNum,
                                                              @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(residentService.adminVisitorPage(recordStatus, keyword, pageNum, pageSize));
    }

    @PostMapping("/visitors/{id}/confirm")
    public Result<Void> confirmVisitor(@PathVariable Long id) {
        residentService.reviewVisitor(AuthContext.require().getId(), id, true);
        return Result.ok();
    }

    @PostMapping("/visitors/{id}/cancel")
    public Result<Void> cancelVisitor(@PathVariable Long id) {
        residentService.reviewVisitor(AuthContext.require().getId(), id, false);
        return Result.ok();
    }

    @GetMapping("/vehicles")
    public Result<PageResult<VehicleRegistration>> vehiclePage(@RequestParam(required = false) String recordStatus,
                                                               @RequestParam(required = false) String keyword,
                                                               @RequestParam(defaultValue = "1") int pageNum,
                                                               @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(residentService.adminVehiclePage(recordStatus, keyword, pageNum, pageSize));
    }

    @PostMapping("/vehicles/{id}/confirm")
    public Result<Void> confirmVehicle(@PathVariable Long id) {
        residentService.reviewVehicle(AuthContext.require().getId(), id, true);
        return Result.ok();
    }

    @PostMapping("/vehicles/{id}/cancel")
    public Result<Void> cancelVehicle(@PathVariable Long id) {
        residentService.reviewVehicle(AuthContext.require().getId(), id, false);
        return Result.ok();
    }
}
