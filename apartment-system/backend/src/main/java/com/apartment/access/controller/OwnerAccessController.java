package com.apartment.access.controller;

import com.apartment.access.service.AccessService;
import com.apartment.access.vo.AccessPermissionVO;
import com.apartment.auth.AuthContext;
import com.apartment.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 业主端：查看本人门禁授权状态。
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerAccessController {

    private final AccessService accessService;

    public OwnerAccessController(AccessService accessService) {
        this.accessService = accessService;
    }

    @GetMapping("/permissions")
    public Result<List<AccessPermissionVO>> myPermissions() {
        return Result.ok(accessService.ownerPermissions(AuthContext.require().getId()));
    }
}
