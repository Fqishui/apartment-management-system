package com.apartment.log;

import com.apartment.common.PageResult;
import com.apartment.log.vo.LoginLogVO;
import com.apartment.log.vo.OperationLogVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 系统日志只读查询：登录日志与操作日志。
 */
@Service
public class AdminLogService {

    private final LoginLogMapper loginLogMapper;
    private final OperationLogMapper operationLogMapper;

    public AdminLogService(LoginLogMapper loginLogMapper, OperationLogMapper operationLogMapper) {
        this.loginLogMapper = loginLogMapper;
        this.operationLogMapper = operationLogMapper;
    }

    public PageResult<LoginLogVO> pageLoginLogs(String keyword, String result, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = loginLogMapper.countLoginLogs(keyword, result);
        List<LoginLogVO> list = loginLogMapper.pageLoginLogs(keyword, result, (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    public PageResult<OperationLogVO> pageOperationLogs(String module, String result, String keyword,
                                                        int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = operationLogMapper.countOperationLogs(module, result, keyword);
        List<OperationLogVO> list = operationLogMapper.pageOperationLogs(module, result, keyword,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }
}
