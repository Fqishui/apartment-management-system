package com.apartment.resident.controller;

import com.apartment.auth.AuthContext;
import com.apartment.common.Result;
import com.apartment.resident.dto.VehicleApplyRequest;
import com.apartment.resident.dto.VisitorApplyRequest;
import com.apartment.resident.entity.VehicleRegistration;
import com.apartment.resident.entity.VisitorReservation;
import com.apartment.resident.service.ResidentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 业主端：访客预约与车辆登记。
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerResidentController {

    private final ResidentService residentService;

    public OwnerResidentController(ResidentService residentService) {
        this.residentService = residentService;
    }

    @PostMapping("/visitors")
    public Result<Long> submitVisitor(@Valid @RequestBody VisitorApplyRequest request) {
        return Result.ok(residentService.submitVisitor(AuthContext.require().getId(), request));
    }

    @GetMapping("/visitors")
    public Result<List<VisitorReservation>> myVisitors() {
        return Result.ok(residentService.ownerVisitors(AuthContext.require().getId()));
    }

    @PutMapping("/visitors/{id}/cancel")
    public Result<Void> cancelVisitor(@PathVariable Long id) {
        residentService.cancelVisitor(AuthContext.require().getId(), id);
        return Result.ok();
    }

    @PostMapping("/vehicles")
    public Result<Long> submitVehicle(@Valid @RequestBody VehicleApplyRequest request) {
        return Result.ok(residentService.submitVehicle(AuthContext.require().getId(), request));
    }

    @GetMapping("/vehicles")
    public Result<List<VehicleRegistration>> myVehicles() {
        return Result.ok(residentService.ownerVehicles(AuthContext.require().getId()));
    }

    @PutMapping("/vehicles/{id}/cancel")
    public Result<Void> cancelVehicle(@PathVariable Long id) {
        residentService.cancelVehicle(AuthContext.require().getId(), id);
        return Result.ok();
    }
}
