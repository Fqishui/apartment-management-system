package com.apartment.application.service;

import com.apartment.access.mapper.AccessPermissionMapper;
import com.apartment.access.mapper.VoucherMapper;
import com.apartment.access.service.VoucherService;
import com.apartment.account.entity.SysAccount;
import com.apartment.account.mapper.SysAccountMapper;
import com.apartment.application.dto.CheckInApplyRequest;
import com.apartment.application.dto.CheckOutApplyRequest;
import com.apartment.application.dto.ReviewRequest;
import com.apartment.application.entity.ApprovalRecord;
import com.apartment.application.entity.HousingApplication;
import com.apartment.application.entity.StayRecord;
import com.apartment.application.mapper.ApplicationMapper;
import com.apartment.application.mapper.ApplicationQueryMapper;
import com.apartment.application.mapper.ApprovalMapper;
import com.apartment.application.mapper.StayMapper;
import com.apartment.application.mapper.StayQueryMapper;
import com.apartment.application.vo.ApplicationVO;
import com.apartment.application.vo.ProgressVO;
import com.apartment.application.vo.StayVO;
import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.finance.FeeType;
import com.apartment.finance.dto.RefundApplyRequest;
import com.apartment.finance.entity.Bill;
import com.apartment.finance.mapper.BillMapper;
import com.apartment.finance.service.BillService;
import com.apartment.finance.service.RefundService;
import com.apartment.log.OperationLogMapper;
import com.apartment.room.entity.Room;
import com.apartment.room.mapper.RoomMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 入住与退房业务。
 * 核心约束：
 * 1. 提交申请、审批通过、正式入住是三个不同阶段，房间占用只由"确认入住"改变；
 * 2. 确认入住与退房办结在事务内先锁申请、再锁房间、最后锁入住记录；
 * 3. 所有状态流转都用条件更新，受影响行数不为 1 即抛出异常并整体回滚。
 */
@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);
    private static final String MODULE_APPLICATION = "APPLICATION";
    private static final String STAGE_REVIEW = "REVIEW";
    private static final String STAGE_COMPLETE = "COMPLETE";

    private final ApplicationMapper applicationMapper;
    private final ApplicationQueryMapper applicationQueryMapper;
    private final ApprovalMapper approvalMapper;
    private final StayMapper stayMapper;
    private final StayQueryMapper stayQueryMapper;
    private final RoomMapper roomMapper;
    private final SysAccountMapper accountMapper;
    private final AccessPermissionMapper accessPermissionMapper;
    private final VoucherMapper voucherMapper;
    private final OperationLogMapper operationLogMapper;
    private final VoucherService voucherService;
    private final BillService billService;
    private final BillMapper billMapper;
    private final RefundService refundService;

    public ApplicationService(ApplicationMapper applicationMapper,
                              ApplicationQueryMapper applicationQueryMapper,
                              ApprovalMapper approvalMapper,
                              StayMapper stayMapper,
                              StayQueryMapper stayQueryMapper,
                              RoomMapper roomMapper,
                              SysAccountMapper accountMapper,
                              AccessPermissionMapper accessPermissionMapper,
                              VoucherMapper voucherMapper,
                              OperationLogMapper operationLogMapper,
                              VoucherService voucherService,
                              BillService billService,
                              BillMapper billMapper,
                              RefundService refundService) {
        this.applicationMapper = applicationMapper;
        this.applicationQueryMapper = applicationQueryMapper;
        this.approvalMapper = approvalMapper;
        this.stayMapper = stayMapper;
        this.stayQueryMapper = stayQueryMapper;
        this.roomMapper = roomMapper;
        this.accountMapper = accountMapper;
        this.accessPermissionMapper = accessPermissionMapper;
        this.voucherMapper = voucherMapper;
        this.operationLogMapper = operationLogMapper;
        this.voucherService = voucherService;
        this.billService = billService;
        this.billMapper = billMapper;
        this.refundService = refundService;
    }

    // ------------------------------------------------------------------
    // 业主：提交入住申请
    // ------------------------------------------------------------------
    @Transactional
    public Long submitCheckIn(Long ownerId, CheckInApplyRequest request) {
        SysAccount account = accountMapper.findById(ownerId);
        if (account == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账号不存在");
        }
        if (!BizConst.AuditStatus.APPROVED.equals(account.getAuditStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "身份审核未通过，暂不能提交入住申请");
        }
        if (BizConst.AccountStatus.DISABLED.equals(account.getAccountStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已停用");
        }

        // 同一个请求标识重复提交，直接返回原来的申请
        HousingApplication exists = applicationMapper.findByRequestKey(ownerId, request.getRequestKey());
        if (exists != null) {
            return exists.getId();
        }

        Room room = roomMapper.findById(request.getRoomId());
        if (room == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "房间不存在");
        }
        if (BizConst.RoomStatus.DISABLED.equals(room.getUseStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该房间暂不供使用");
        }
        if (!BizConst.RoomStatus.VACANT.equals(room.getUseStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该房间已入住，请选择其他空置房间");
        }

        HousingApplication application = new HousingApplication();
        application.setApplicationType("CHECK_IN");
        application.setOwnerId(ownerId);
        application.setRoomId(room.getId());
        application.setRequestKey(request.getRequestKey());
        application.setRemark(request.getRemark());
        application.setApplicationStatus(BizConst.ApplicationStatus.SUBMITTED);
        applicationMapper.insert(application);
        return application.getId();
    }

    // ------------------------------------------------------------------
    // 业主：提交退房申请
    // ------------------------------------------------------------------
    @Transactional
    public Long submitCheckOut(Long ownerId, CheckOutApplyRequest request) {
        StayRecord stay = stayMapper.findById(request.getStayId());
        if (stay == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "入住记录不存在");
        }
        if (!stay.getOwnerId().equals(ownerId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能对本人的入住记录提交退房");
        }
        if (!BizConst.StayStatus.ACTIVE.equals(stay.getStayStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该入住已结束，无需退房");
        }

        HousingApplication exists = applicationMapper.findByRequestKey(ownerId, request.getRequestKey());
        if (exists != null) {
            return exists.getId();
        }
        if (applicationMapper.countOpenCheckOut(ownerId, stay.getId()) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该入住已有待处理的退房申请");
        }

        HousingApplication application = new HousingApplication();
        application.setApplicationType("CHECK_OUT");
        application.setOwnerId(ownerId);
        application.setRoomId(stay.getRoomId());
        application.setRelatedStayId(stay.getId());
        application.setRequestKey(request.getRequestKey());
        application.setRemark(request.getRemark());
        application.setApplicationStatus(BizConst.ApplicationStatus.SUBMITTED);
        applicationMapper.insert(application);
        return application.getId();
    }

    // ------------------------------------------------------------------
    // 进度查询：只能看本人的申请
    // ------------------------------------------------------------------
    public ProgressVO progress(Long accountId, Long applicationId, boolean isAdmin) {
        HousingApplication application = applicationMapper.findById(applicationId);
        if (application == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "申请不存在");
        }
        if (!isAdmin && !application.getOwnerId().equals(accountId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能查看本人的申请");
        }

        ProgressVO vo = new ProgressVO();
        vo.setApplication(applicationQueryMapper.findVOById(applicationId));
        vo.setApprovals(approvalMapper.listByApplication(applicationId));

        Long stayId = application.getRelatedStayId();
        if (stayId == null) {
            StayRecord stay = stayMapper.findByCheckinApplication(applicationId);
            if (stay != null) {
                stayId = stay.getId();
            }
        }
        if (stayId != null) {
            StayVO stayVO = stayQueryMapper.findVOById(stayId);
            vo.setStay(stayVO);
        }
        return vo;
    }

    public PageResult<ApplicationVO> ownerPage(Long ownerId, String applicationStatus, String applicationType,
                                               int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = applicationMapper.countForOwner(ownerId, applicationStatus, applicationType);
        List<ApplicationVO> list = applicationMapper.pageForOwner(ownerId, applicationStatus, applicationType,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    public PageResult<ApplicationVO> adminPage(String applicationStatus, String applicationType, String keyword,
                                               int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        long total = applicationMapper.countForAdmin(applicationStatus, applicationType, keyword);
        List<ApplicationVO> list = applicationMapper.pageForAdmin(applicationStatus, applicationType, keyword,
                (page - 1) * size, size);
        return new PageResult<>(total, page, size, list);
    }

    public List<StayVO> ownerStays(Long ownerId, String stayStatus) {
        return stayQueryMapper.listVOByOwner(ownerId, stayStatus);
    }

    // ------------------------------------------------------------------
    // 管理员：审批（只改变审核阶段，不产生入住记录）
    // ------------------------------------------------------------------
    @Transactional
    public void review(Long adminId, Long applicationId, ReviewRequest request) {
        HousingApplication application = applicationMapper.lockById(applicationId);
        if (application == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "申请不存在");
        }
        if (!BizConst.ApplicationStatus.SUBMITTED.equals(application.getApplicationStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该申请已处理，不能重复审批");
        }
        if (approvalMapper.countByStage(applicationId, STAGE_REVIEW) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该申请已有审核记录");
        }

        boolean approved = Boolean.TRUE.equals(request.getApproved());
        ApprovalRecord record = new ApprovalRecord();
        record.setApplicationId(applicationId);
        record.setAdminId(adminId);
        record.setProcessStage(STAGE_REVIEW);
        record.setProcessResult(approved ? "APPROVED" : "REJECTED");
        record.setOpinion(request.getOpinion());
        approvalMapper.insert(record);

        String target = approved ? BizConst.ApplicationStatus.APPROVED : BizConst.ApplicationStatus.REJECTED;
        if (applicationMapper.changeStatus(applicationId, BizConst.ApplicationStatus.SUBMITTED, target) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "申请状态已变化，请刷新后重试");
        }
        operationLogMapper.insert(adminId, MODULE_APPLICATION,
                approved ? "APPROVE_APPLICATION" : "REJECT_APPLICATION", applicationId, "SUCCESS");
    }

    // ------------------------------------------------------------------
    // 管理员：确认入住（产生正式入住记录、占用房间、建立门禁待配置记录）
    // ------------------------------------------------------------------
    @Transactional
    public Long confirmCheckIn(Long adminId, Long applicationId, String opinion) {
        HousingApplication application = applicationMapper.lockById(applicationId);
        if (application == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "申请不存在");
        }
        if (!"CHECK_IN".equals(application.getApplicationType())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该申请不是入住申请");
        }

        // 幂等：已经产生入住记录时直接返回，不重复插入
        StayRecord exists = stayMapper.findByCheckinApplication(applicationId);
        if (exists != null) {
            return exists.getId();
        }
        if (!BizConst.ApplicationStatus.APPROVED.equals(application.getApplicationStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "只有审批通过的申请才能确认入住");
        }

        Room room = roomMapper.lockById(application.getRoomId());
        if (room == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "房间不存在");
        }
        if (!BizConst.RoomStatus.VACANT.equals(room.getUseStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "房间已被占用，请重新核对房源");
        }
        if (stayMapper.findActiveByRoom(room.getId()) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "该房间已有有效入住记录");
        }
        if (roomMapper.markOccupied(room.getId()) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "房间状态已变化，请重新核对");
        }

        StayRecord stay = new StayRecord();
        stay.setCheckinApplicationId(applicationId);
        stay.setOwnerId(application.getOwnerId());
        stay.setRoomId(application.getRoomId());
        stay.setStayStatus(BizConst.StayStatus.ACTIVE);
        stayMapper.insert(stay);

        if (approvalMapper.countByStage(applicationId, STAGE_COMPLETE) == 0) {
            ApprovalRecord record = new ApprovalRecord();
            record.setApplicationId(applicationId);
            record.setAdminId(adminId);
            record.setProcessStage(STAGE_COMPLETE);
            record.setProcessResult("COMPLETED");
            record.setOpinion(opinion);
            approvalMapper.insert(record);
        }
        if (applicationMapper.changeStatus(applicationId, BizConst.ApplicationStatus.APPROVED,
                BizConst.ApplicationStatus.COMPLETED) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "申请状态已变化，请刷新后重试");
        }

        // 只建立待配置的门禁记录，不分配通行区域
        accessPermissionMapper.insertPending(stay.getId(), application.getOwnerId());

        // 凭证只在正式入住确认后签发
        voucherService.issueForStay(stay.getId(), application.getOwnerId());

        // 入住即出首期账单：押金 + 首月房租 + 当期物业费，重复确认入住会自动跳过已存在的账单
        billService.createMoveInBills(adminId, stay.getId(), LocalDate.now());

        operationLogMapper.insert(adminId, MODULE_APPLICATION, "CONFIRM_CHECK_IN", applicationId, "SUCCESS");
        return stay.getId();
    }

    // ------------------------------------------------------------------
    // 管理员：退房办结（关入住、放房间、撤门禁、作废凭证，同一事务）
    // ------------------------------------------------------------------
    @Transactional
    public void completeCheckOut(Long adminId, Long applicationId, String opinion) {
        HousingApplication application = applicationMapper.lockById(applicationId);
        if (application == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "申请不存在");
        }
        if (!"CHECK_OUT".equals(application.getApplicationType())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该申请不是退房申请");
        }
        // 幂等：已办结直接返回
        if (approvalMapper.countByStage(applicationId, STAGE_COMPLETE) > 0) {
            return;
        }
        if (!BizConst.ApplicationStatus.APPROVED.equals(application.getApplicationStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "只有审批通过的退房申请才能办结");
        }
        if (application.getRelatedStayId() == null) {
            throw new BusinessException(ResultCode.CONFLICT, "退房申请缺少关联入住记录");
        }

        // 加锁顺序：申请 -> 房间 -> 入住记录，避免不同流程反向加锁造成死锁
        StayRecord stayPreview = stayMapper.findById(application.getRelatedStayId());
        if (stayPreview == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "入住记录不存在");
        }
        Room room = roomMapper.lockById(stayPreview.getRoomId());
        if (room == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "房间不存在");
        }
        StayRecord stay = stayMapper.lockById(stayPreview.getId());

        if (!stay.getOwnerId().equals(application.getOwnerId())
                || !stay.getRoomId().equals(application.getRoomId())) {
            throw new BusinessException(ResultCode.CONFLICT, "退房申请与入住记录的业主或房间不一致");
        }
        if (!BizConst.StayStatus.ACTIVE.equals(stay.getStayStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "该入住已结束");
        }
        if (stayMapper.closeStay(stay.getId()) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "入住记录状态已变化，请刷新后重试");
        }
        if (roomMapper.markVacant(room.getId()) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "房间状态异常，无法释放");
        }

        accessPermissionMapper.invalidateByStay(stay.getId());
        voucherMapper.invalidateByStay(stay.getId());

        ApprovalRecord record = new ApprovalRecord();
        record.setApplicationId(applicationId);
        record.setAdminId(adminId);
        record.setProcessStage(STAGE_COMPLETE);
        record.setProcessResult("COMPLETED");
        record.setOpinion(opinion);
        approvalMapper.insert(record);

        if (applicationMapper.changeStatus(applicationId, BizConst.ApplicationStatus.APPROVED,
                BizConst.ApplicationStatus.COMPLETED) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "申请状态已变化，请刷新后重试");
        }

        // 退房办结后作废该入住下所有未缴账单，避免账单挂在已退房的入住记录上
        int cancelled = billMapper.cancelPendingByStay(stay.getId());
        if (cancelled > 0) {
            log.info("退房办结自动作废未缴账单 {} 张，stayId={}", cancelled, stay.getId());
        }

        // 退房办结后自动为已缴押金发起退款，后续走物业审批；失败不影响退房本身
        Bill deposit = billMapper.findByStayFeeType(stay.getId(), FeeType.DEPOSIT.name());
        if (deposit != null && "PAID".equals(deposit.getBillStatus())) {
            try {
                RefundApplyRequest refund = new RefundApplyRequest();
                refund.setReason("退房办结，押金原路退回");
                refundService.apply(stay.getOwnerId(), deposit.getId(), refund);
            } catch (BusinessException e) {
                log.warn("押金退款申请未创建 stayId={}：{}", stay.getId(), e.getMessage());
            }
        }

        operationLogMapper.insert(adminId, MODULE_APPLICATION, "COMPLETE_CHECK_OUT", applicationId, "SUCCESS");
    }
}
