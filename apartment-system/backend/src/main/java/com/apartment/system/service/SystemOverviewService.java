package com.apartment.system.service;

import com.apartment.account.mapper.SysAccountMapper;
import com.apartment.common.BizConst;
import com.apartment.log.LoginLogMapper;
import com.apartment.log.OperationLogMapper;
import com.apartment.system.vo.SystemOverviewVO;
import org.springframework.stereotype.Service;

/**
 * 系统级概览：只读取账号与日志统计，不干预业务数据，业务统计统一走运营端接口。
 */
@Service
public class SystemOverviewService {

    private final SysAccountMapper accountMapper;
    private final LoginLogMapper loginLogMapper;
    private final OperationLogMapper operationLogMapper;

    public SystemOverviewService(SysAccountMapper accountMapper,
                                 LoginLogMapper loginLogMapper,
                                 OperationLogMapper operationLogMapper) {
        this.accountMapper = accountMapper;
        this.loginLogMapper = loginLogMapper;
        this.operationLogMapper = operationLogMapper;
    }

    public SystemOverviewVO overview() {
        SystemOverviewVO vo = new SystemOverviewVO();
        vo.setAdmins(accountMapper.countAccounts(null, BizConst.Role.ADMIN, null, null));
        vo.setOperators(accountMapper.countAccounts(null, BizConst.Role.OPERATOR, null, null));
        vo.setOwners(accountMapper.countAccounts(null, BizConst.Role.OWNER, null, null));
        vo.setPendingOwners(accountMapper.countAccounts(null, BizConst.Role.OWNER,
                BizConst.AuditStatus.PENDING, null));
        vo.setDisabledAccounts(accountMapper.countAccounts(null, null, null,
                BizConst.AccountStatus.DISABLED));
        vo.setTodayLogins(loginLogMapper.countToday("SUCCESS"));
        vo.setTodayLoginFailures(loginLogMapper.countToday("FAILED"));
        vo.setTodayOperations(operationLogMapper.countToday());
        return vo;
    }
}
