package com.apartment.access.controller;

import com.apartment.access.dto.AccessAreaSaveRequest;
import com.apartment.access.dto.PermissionSaveRequest;
import com.apartment.access.entity.AccessArea;
import com.apartment.access.service.AccessService;
import com.apartment.access.vo.AccessPermissionVO;
import com.apartment.auth.AuthContext;
import com.apartment.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端：门禁区域与授权配置。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminAccessController {

    private final AccessService accessService;

    public AdminAccessController(AccessService accessService) {
        this.accessService = accessService;
    }

    @GetMapping("/access-areas")
    public Result<List<AccessArea>> listAreas() {
        return Result.ok(accessService.listAreas());
    }

    @PostMapping("/access-areas")
    public Result<Long> createArea(@Valid @RequestBody AccessAreaSaveRequest request) {
        return Result.ok(accessService.createArea(AuthContext.require().getId(), request));
    }

    @PutMapping("/access-areas/{id}")
    public Result<Void> updateArea(@PathVariable Long id, @Valid @RequestBody AccessAreaSaveRequest request) {
        accessService.updateArea(AuthContext.require().getId(), id, request);
        return Result.ok();
    }

    @GetMapping("/permissions")
    public Result<List<AccessPermissionVO>> listPermissions(@RequestParam(required = false) Long ownerId,
                                                            @RequestParam(required = false) Long stayId,
                                                            @RequestParam(required = false) String permissionStatus) {
        return Result.ok(accessService.listPermissions(ownerId, stayId, permissionStatus));
    }

    @PostMapping("/permissions")
    public Result<Long> grant(@Valid @RequestBody PermissionSaveRequest request) {
        return Result.ok(accessService.grant(AuthContext.require().getId(), request));
    }

    @PutMapping("/permissions/{id}/revoke")
    public Result<Void> revoke(@PathVariable Long id) {
        accessService.revoke(AuthContext.require().getId(), id);
        return Result.ok();
    }
}
