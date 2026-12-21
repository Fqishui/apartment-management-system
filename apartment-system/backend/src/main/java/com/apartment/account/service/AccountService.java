package com.apartment.account.service;

import com.apartment.account.dto.AuditRequest;
import com.apartment.account.dto.LoginRequest;
import com.apartment.account.dto.OperatorCreateRequest;
import com.apartment.account.dto.PasswordChangeRequest;
import com.apartment.account.dto.ProfileUpdateRequest;
import com.apartment.account.dto.RegisterRequest;
import com.apartment.account.entity.ResidentProfile;
import com.apartment.account.entity.SysAccount;
import com.apartment.account.mapper.ResidentProfileMapper;
import com.apartment.account.mapper.SysAccountMapper;
import com.apartment.account.vo.AccountRowVO;
import com.apartment.account.vo.LoginVO;
import com.apartment.account.vo.ProfileVO;
import com.apartment.auth.JwtUtil;
import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.log.LoginLogMapper;
import com.apartment.log.OperationLogMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 账号与档案业务：注册、登录、个人资料、用户审核与用户管理。
 */
@Service
public class AccountService {

    private static final String MODULE_USER = "USER";

    private final SysAccountMapper accountMapper;
    private final ResidentProfileMapper profileMapper;
    private final LoginLogMapper loginLogMapper;
    private final OperationLogMapper operationLogMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AccountService(SysAccountMapper accountMapper,
                          ResidentProfileMapper profileMapper,
                          LoginLogMapper loginLogMapper,
                          OperationLogMapper operationLogMapper,
                          PasswordEncoder passwordEncoder,
                          JwtUtil jwtUtil) {
        this.accountMapper = accountMapper;
        this.profileMapper = profileMapper;
        this.loginLogMapper = loginLogMapper;
        this.operationLogMapper = operationLogMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 业主注册：账号状态为待审核，管理员账号不通过此流程创建。
     */
    @Transactional
    public void register(RegisterRequest request) {
        if (accountMapper.findByUsername(request.getUsername()) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }

        SysAccount account = new SysAccount();
        account.setUsername(request.getUsername());
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setRole(BizConst.Role.OWNER);
        account.setAuditStatus(BizConst.AuditStatus.PENDING);
        account.setAccountStatus(BizConst.AccountStatus.ENABLED);
        account.setDisplayName(request.getDisplayName());
        accountMapper.insert(account);

        ResidentProfile profile = new ResidentProfile();
        profile.setOwnerId(account.getId());
        profile.setRealName(request.getRealName());
        profile.setPhone(request.getPhone());
        profile.setVerifyStatus(BizConst.AuditStatus.PENDING);
        profileMapper.insert(profile);
    }

    /**
     * 登录：校验口令、启停状态与登录入口，成功后签发令牌并记录登录日志。
     * 注意：本方法不加事务。登录失败会抛异常，若放在同一事务里，失败日志会被一起回滚。
     */
    public LoginVO login(LoginRequest request) {
        SysAccount account = accountMapper.findByUsername(request.getUsername());
        if (account == null) {
            loginLogMapper.insert(null, request.getUsername(), "FAILED", "ACCOUNT_NOT_FOUND");
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!passwordEncoder.matches(request.getPassword(), account.getPasswordHash())) {
            loginLogMapper.insert(account.getId(), request.getUsername(), "FAILED", "PASSWORD_MISMATCH");
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (BizConst.AccountStatus.DISABLED.equals(account.getAccountStatus())) {
            loginLogMapper.insert(account.getId(), request.getUsername(), "FAILED", "ACCOUNT_DISABLED");
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已停用，请联系管理员");
        }
        if (request.getRole() != null && !request.getRole().isEmpty()
                && !request.getRole().equals(account.getRole())) {
            loginLogMapper.insert(account.getId(), request.getUsername(), "FAILED", "ROLE_MISMATCH");
            throw new BusinessException(ResultCode.FORBIDDEN, "该账号不能从此入口登录");
        }

        loginLogMapper.insert(account.getId(), request.getUsername(), "SUCCESS", null);

        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtil.createToken(account.getId(), account.getUsername(), account.getRole()));
        vo.setAccountId(account.getId());
        vo.setUsername(account.getUsername());
        vo.setDisplayName(account.getDisplayName());
        vo.setRole(account.getRole());
        vo.setAuditStatus(account.getAuditStatus());
        vo.setAuditTip(buildAuditTip(account.getAuditStatus()));
        return vo;
    }

    private String buildAuditTip(String auditStatus) {
        if (BizConst.AuditStatus.PENDING.equals(auditStatus)) {
            return "账号正在审核中，可浏览房源，暂不能提交入住申请";
        }
        if (BizConst.AuditStatus.REJECTED.equals(auditStatus)) {
            return "身份审核未通过，请联系管理员";
        }
        return null;
    }

    public ProfileVO getProfile(Long accountId) {
        SysAccount account = accountMapper.findById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        ResidentProfile profile = profileMapper.findByOwnerId(accountId);

        ProfileVO vo = new ProfileVO();
        vo.setAccountId(account.getId());
        vo.setUsername(account.getUsername());
        vo.setDisplayName(account.getDisplayName());
        vo.setRole(account.getRole());
        vo.setAuditStatus(account.getAuditStatus());
        vo.setAccountStatus(account.getAccountStatus());
        vo.setAvatarPath(account.getAvatarPath());
        if (profile != null) {
            vo.setRealName(profile.getRealName());
            vo.setPhone(profile.getPhone());
            vo.setVerifyStatus(profile.getVerifyStatus());
        }
        return vo;
    }

    /**
     * 维护本人资料：只能改自己的显示名称和档案联系方式。
     */
    @Transactional
    public void updateProfile(Long accountId, ProfileUpdateRequest request) {
        SysAccount account = accountMapper.findById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        accountMapper.updateDisplay(accountId, request.getDisplayName(), account.getAvatarPath());
        if (profileMapper.findByOwnerId(accountId) != null) {
            profileMapper.updateBasic(accountId, request.getRealName(), request.getPhone());
        }
    }

    @Transactional
    public void changePassword(Long accountId, PasswordChangeRequest request) {
        SysAccount account = accountMapper.findById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), account.getPasswordHash())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "原密码不正确");
        }
        accountMapper.updatePassword(accountId, passwordEncoder.encode(request.getNewPassword()));
    }

    /**
     * 后台用户管理列表：只列业主，支持用户名/姓名/手机号关键字与审核状态筛选。
     */
    public PageResult<AccountRowVO> pageOwners(String keyword, String auditStatus, int pageNum, int pageSize) {
        int safePage = Math.max(pageNum, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = accountMapper.countOwners(keyword, auditStatus);
        List<AccountRowVO> list = accountMapper.pageOwners(keyword, auditStatus,
                (safePage - 1) * safeSize, safeSize);
        return new PageResult<>(total, safePage, safeSize, list);
    }

    /**
     * 用户审核：同步更新账号审核状态与住户档案核验状态。
     */
    @Transactional
    public void audit(Long adminId, Long accountId, AuditRequest request) {
        SysAccount account = accountMapper.findById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        if (!BizConst.Role.OWNER.equals(account.getRole())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能审核业主账号");
        }
        String newStatus = Boolean.TRUE.equals(request.getApproved())
                ? BizConst.AuditStatus.APPROVED
                : BizConst.AuditStatus.REJECTED;

        accountMapper.updateAuditStatus(accountId, newStatus);
        profileMapper.updateVerifyStatus(accountId, newStatus);
        operationLogMapper.insert(adminId, MODULE_USER,
                Boolean.TRUE.equals(request.getApproved()) ? "APPROVE_USER" : "REJECT_USER",
                accountId, "SUCCESS");
    }

    /**
     * 启用 / 停用账号。
     */
    @Transactional
    public void changeAccountStatus(Long adminId, Long accountId, boolean enabled) {
        SysAccount account = accountMapper.findById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        if (BizConst.Role.ADMIN.equals(account.getRole())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "管理员账号不能在用户管理中停用");
        }
        accountMapper.updateAccountStatus(accountId,
                enabled ? BizConst.AccountStatus.ENABLED : BizConst.AccountStatus.DISABLED);
        operationLogMapper.insert(adminId, MODULE_USER,
                enabled ? "ENABLE_USER" : "DISABLE_USER", accountId, "SUCCESS");
    }

    /**
     * 删除业主账号：已有业务申请的账号不允许删除，避免破坏历史记录。
     */
    @Transactional
    public void removeAccount(Long adminId, Long accountId) {
        SysAccount account = accountMapper.findById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        if (!BizConst.Role.OWNER.equals(account.getRole())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能删除业主账号");
        }
        if (accountMapper.countApplications(accountId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该业主已有业务申请记录，不能删除，请改为停用");
        }
        profileMapper.deleteByOwnerId(accountId);
        accountMapper.deleteById(accountId);
        operationLogMapper.insert(adminId, MODULE_USER, "DELETE_USER", accountId, "SUCCESS");
    }

    /**
     * 管理端账号总览：管理员、运营人员与业主统一分页查询。
     */
    public PageResult<AccountRowVO> pageAccounts(String keyword, String role, String auditStatus,
                                                 String accountStatus, int pageNum, int pageSize) {
        int safePage = Math.max(pageNum, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = accountMapper.countAccounts(keyword, role, auditStatus, accountStatus);
        List<AccountRowVO> list = accountMapper.pageAccounts(keyword, role, auditStatus, accountStatus,
                (safePage - 1) * safeSize, safeSize);
        return new PageResult<>(total, safePage, safeSize, list);
    }

    /**
     * 创建公寓运营人员账号：由管理员创建，审核与启停状态直接生效，创建后即可登录物业服务工作台。
     */
    @Transactional
    public Long createOperator(Long adminId, OperatorCreateRequest request) {
        if (accountMapper.findByUsername(request.getUsername()) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }
        SysAccount account = new SysAccount();
        account.setUsername(request.getUsername());
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setRole(BizConst.Role.OPERATOR);
        account.setAuditStatus(BizConst.AuditStatus.APPROVED);
        account.setAccountStatus(BizConst.AccountStatus.ENABLED);
        account.setDisplayName(request.getDisplayName());
        accountMapper.insert(account);
        operationLogMapper.insert(adminId, MODULE_USER, "CREATE_OPERATOR", account.getId(), "SUCCESS");
        return account.getId();
    }
}
