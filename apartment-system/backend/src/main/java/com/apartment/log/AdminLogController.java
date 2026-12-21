package com.apartment.log;

import com.apartment.common.PageResult;
import com.apartment.common.Result;
import com.apartment.log.vo.LoginLogVO;
import com.apartment.log.vo.OperationLogVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：系统日志查询（只读）。
 * /api/admin/** 由拦截器统一校验 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/admin/logs")
public class AdminLogController {

    private final AdminLogService adminLogService;

    public AdminLogController(AdminLogService adminLogService) {
        this.adminLogService = adminLogService;
    }

    @GetMapping("/login")
    public Result<PageResult<LoginLogVO>> loginLogs(@RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) String result,
                                                    @RequestParam(defaultValue = "1") int pageNum,
                                                    @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(adminLogService.pageLoginLogs(keyword, result, pageNum, pageSize));
    }

    @GetMapping("/operation")
    public Result<PageResult<OperationLogVO>> operationLogs(@RequestParam(required = false) String module,
                                                            @RequestParam(required = false) String result,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(defaultValue = "1") int pageNum,
                                                            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(adminLogService.pageOperationLogs(module, result, keyword, pageNum, pageSize));
    }
}
