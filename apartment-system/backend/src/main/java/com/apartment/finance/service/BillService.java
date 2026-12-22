package com.apartment.finance.service;

import com.apartment.account.entity.SysAccount;
import com.apartment.account.mapper.SysAccountMapper;
import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.PageResult;
import com.apartment.common.ResultCode;
import com.apartment.finance.FeeType;
import com.apartment.finance.dto.BillGenerateRequest;
import com.apartment.finance.dto.BillManualRequest;
import com.apartment.finance.entity.Bill;
import com.apartment.finance.entity.FeeRule;
import com.apartment.finance.mapper.BillMapper;
import com.apartment.finance.mapper.FeeRuleMapper;
import com.apartment.finance.vo.BillSummaryVO;
import com.apartment.finance.vo.BillVO;
import com.apartment.finance.vo.FinanceOverviewVO;
import com.apartment.finance.vo.GenerateResultVO;
import com.apartment.finance.vo.StayRoomVO;
import com.apartment.log.OperationLogMapper;
import com.apartment.room.entity.Room;
import com.apartment.room.mapper.RoomMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 账单业务：按月批量开单、手工补单、作废，以及业主与物业两端的分页查询。
 * 核心约束：
 * 1. 同房间同费用类型同所属期只能有一张账单（唯一键 + 预检双重保证）；
 * 2. 逾期不落库，查询时按截止日期与当天比较动态判定；
 * 3. 批量开单缺租金 / 缺面积 / 缺收费标准时计入 missing，不中断整批。
 */
@Service
public class BillService {

    private static final String MODULE_FINANCE = "FINANCE";
    private static final String STATUS_PENDING = "PENDING";
    private static final String SOURCE_AUTO = "AUTO";
    private static final String SOURCE_MANUAL = "MANUAL";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final BillMapper billMapper;
    private final FeeRuleMapper feeRuleMapper;
    private final RoomMapper roomMapper;
    private final SysAccountMapper accountMapper;
    private final OperationLogMapper operationLogMapper;

    public BillService(BillMapper billMapper, FeeRuleMapper feeRuleMapper, RoomMapper roomMapper,
                       SysAccountMapper accountMapper, OperationLogMapper operationLogMapper) {
        this.billMapper = billMapper;
        this.feeRuleMapper = feeRuleMapper;
        this.roomMapper = roomMapper;
        this.accountMapper = accountMapper;
        this.operationLogMapper = operationLogMapper;
    }

    // ------------------------------------------------------------------
    // 业主端
    // ------------------------------------------------------------------
    public PageResult<BillVO> ownerPage(Long ownerId, String status, String feeType, int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        String statusValue = trim(status);
        String feeTypeValue = trim(feeType);
        long total = billMapper.countForOwner(ownerId, statusValue, feeTypeValue);
        List<BillVO> list = billMapper.pageForOwner(ownerId, statusValue, feeTypeValue, (page - 1) * size, size);
        list.forEach(this::fillFeeTypeName);
        return new PageResult<>(total, page, size, list);
    }

    public BillSummaryVO ownerSummary(Long ownerId) {
        BillSummaryVO summary = billMapper.ownerSummary(ownerId);
        if (summary == null) {
            summary = new BillSummaryVO();
        }
        summary.setPendingCount(zero(summary.getPendingCount()));
        summary.setPendingAmount(zero(summary.getPendingAmount()));
        summary.setOverdueCount(zero(summary.getOverdueCount()));
        summary.setOverdueAmount(zero(summary.getOverdueAmount()));
        summary.setPaidCount(zero(summary.getPaidCount()));
        summary.setPaidAmount(zero(summary.getPaidAmount()));
        List<BillVO> recent = billMapper.pageForOwner(ownerId, null, null, 0, 5);
        recent.forEach(this::fillFeeTypeName);
        summary.setRecentBills(recent);
        return summary;
    }

    /**
     * 业主查看账单详情：不属于本人的账单按不存在处理，避免泄露他人账务。
     */
    public BillVO ownerDetail(Long ownerId, Long id) {
        BillVO vo = billMapper.findVOById(id);
        if (vo == null || !ownerId.equals(vo.getOwnerId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账单不存在");
        }
        fillFeeTypeName(vo);
        return vo;
    }

    // ------------------------------------------------------------------
    // 物业端 / 管理端概览
    // ------------------------------------------------------------------
    public PageResult<BillVO> operatorPage(String keyword, String status, String feeType, String period,
                                           int pageNum, int pageSize) {
        return adminPage(keyword, status, feeType, period, pageNum, pageSize);
    }

    public PageResult<BillVO> adminPage(String keyword, String status, String feeType, String period,
                                        int pageNum, int pageSize) {
        int page = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        String keywordValue = trim(keyword);
        String statusValue = trim(status);
        String feeTypeValue = trim(feeType);
        String periodValue = trim(period);
        long total = billMapper.countForAdmin(keywordValue, statusValue, feeTypeValue, periodValue);
        List<BillVO> list = billMapper.pageForAdmin(keywordValue, statusValue, feeTypeValue, periodValue,
                (page - 1) * size, size);
        list.forEach(this::fillFeeTypeName);
        return new PageResult<>(total, page, size, list);
    }

    public FinanceOverviewVO adminOverview() {
        FinanceOverviewVO vo = billMapper.adminOverview();
        if (vo == null) {
            vo = new FinanceOverviewVO();
        }
        vo.setTotalReceivable(zero(vo.getTotalReceivable()));
        vo.setTotalReceived(zero(vo.getTotalReceived()));
        vo.setPendingCount(zero(vo.getPendingCount()));
        vo.setPendingAmount(zero(vo.getPendingAmount()));
        vo.setOverdueCount(zero(vo.getOverdueCount()));
        vo.setOverdueAmount(zero(vo.getOverdueAmount()));
        vo.setMonthReceived(zero(vo.getMonthReceived()));
        vo.setRefundedAmount(zero(vo.getRefundedAmount()));
        vo.setRefundedCount(zero(vo.getRefundedCount()));
        return vo;
    }

    // ------------------------------------------------------------------
    // 物业端：批量开单
    // ------------------------------------------------------------------
    /**
     * 按所属期为全部在住记录生成房租与物业费账单：
     * 房租取房间月租金；物业费按 ROOM > BUILDING > GLOBAL 匹配规则，BY_AREA 用面积乘单价。
     */
    @Transactional
    public GenerateResultVO generate(Long operatorId, BillGenerateRequest request) {
        String period = requirePeriod(request.getPeriod());
        LocalDate dueDate = requireDate(request.getDueDate());

        List<StayRoomVO> stays = billMapper.listActiveStays();
        int generated = 0;
        int skipped = 0;
        List<String> missing = new ArrayList<>();
        for (StayRoomVO stay : stays) {
            // 房租：金额直接取房间月租金
            if (stay.getMonthlyRent() == null) {
                missing.add(roomLabel(stay) + "：缺少月租金");
            } else {
                int result = insertAutoBill(stay, FeeType.RENT, null, stay.getMonthlyRent(), period, dueDate);
                if (result == 1) {
                    generated++;
                } else {
                    skipped++;
                }
            }
            // 物业费：先匹配收费标准，再按计费方式算出金额
            FeeRule rule = feeRuleMapper.findMatched(FeeType.PROPERTY.name(), stay.getBuildingId(), stay.getRoomId());
            if (rule == null) {
                missing.add(roomLabel(stay) + "：缺少物业费收费标准");
                continue;
            }
            BigDecimal amount = calcAmount(rule, stay);
            if (amount == null) {
                missing.add(roomLabel(stay) + "：缺少建筑面积");
                continue;
            }
            int result = insertAutoBill(stay, FeeType.PROPERTY, rule.getId(), amount, period, dueDate);
            if (result == 1) {
                generated++;
            } else {
                skipped++;
            }
        }
        operationLogMapper.insert(operatorId, MODULE_FINANCE, "GENERATE_BILL", null, "SUCCESS");
        return new GenerateResultVO(generated, skipped, missing);
    }

    // ------------------------------------------------------------------
    // 入住确认：生成首期账单（押金 + 首月房租 + 当期物业费）
    // ------------------------------------------------------------------
    /**
     * 确认入住时自动开首期账单：押金按一个月租金、房租按入住当月的所属期、物业费按当期标准。
     * 同一房间同一费用类型同一所属期已存在时自动跳过，重复确认入住不会重复开单；
     * 缺少月租金或物业费标准时跳过该笔并在结果里说明，由物业后续补单，不影响入住本身。
     */
    @Transactional
    public GenerateResultVO createMoveInBills(Long operatorId, Long stayId, LocalDate checkinDate) {
        StayRoomVO stay = billMapper.findStayRoom(stayId);
        if (stay == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "入住记录不存在");
        }
        String period = checkinDate.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        LocalDate dueDate = checkinDate.plusDays(7);

        int generated = 0;
        int skipped = 0;
        List<String> missing = new ArrayList<>();

        if (stay.getMonthlyRent() == null) {
            missing.add(roomLabel(stay) + "：缺少月租金，押金与首月房租未生成");
        } else {
            // 押金与首月房租同属入住当月，靠费用类型区分，不会互相冲突
            int deposit = insertAutoBill(stay, FeeType.DEPOSIT, null, stay.getMonthlyRent(), period, dueDate);
            int rent = insertAutoBill(stay, FeeType.RENT, null, stay.getMonthlyRent(), period, dueDate);
            generated += (deposit == 1 ? 1 : 0) + (rent == 1 ? 1 : 0);
            skipped += (deposit == 0 ? 1 : 0) + (rent == 0 ? 1 : 0);
        }

        FeeRule rule = feeRuleMapper.findMatched(FeeType.PROPERTY.name(), stay.getBuildingId(), stay.getRoomId());
        if (rule == null) {
            missing.add(roomLabel(stay) + "：缺少物业费收费标准");
        } else {
            BigDecimal amount = calcAmount(rule, stay);
            if (amount == null) {
                missing.add(roomLabel(stay) + "：缺少建筑面积");
            } else {
                int property = insertAutoBill(stay, FeeType.PROPERTY, rule.getId(), amount, period, dueDate);
                generated += property == 1 ? 1 : 0;
                skipped += property == 0 ? 1 : 0;
            }
        }

        operationLogMapper.insert(operatorId, MODULE_FINANCE, "MOVE_IN_BILL", stayId, "SUCCESS");
        return new GenerateResultVO(generated, skipped, missing);
    }

    /**
     * 生成一条自动账单，返回 1 表示新增、0 表示已存在而跳过。
     */    private int insertAutoBill(StayRoomVO stay, FeeType feeType, Long feeRuleId, BigDecimal amount,
                               String period, LocalDate dueDate) {
        if (billMapper.findByRoomFeePeriod(stay.getRoomId(), feeType.name(), period) != null) {
            return 0;
        }
        Bill bill = new Bill();
        bill.setBillNo(autoBillNo(period, feeType, stay.getStayId()));
        bill.setOwnerId(stay.getOwnerId());
        bill.setRoomId(stay.getRoomId());
        bill.setStayId(stay.getStayId());
        bill.setFeeType(feeType.name());
        bill.setFeeRuleId(feeRuleId);
        bill.setPeriod(period);
        bill.setAmount(amount == null ? BigDecimal.ZERO : amount.setScale(2, RoundingMode.HALF_UP));
        bill.setDueDate(dueDate);
        bill.setBillStatus(STATUS_PENDING);
        bill.setSource(SOURCE_AUTO);
        try {
            return billMapper.insert(bill);
        } catch (DuplicateKeyException e) {
            // 并发开单时由唯一键兜底，视为已生成
            return 0;
        }
    }

    private BigDecimal calcAmount(FeeRule rule, StayRoomVO stay) {
        if ("BY_AREA".equals(rule.getCalcMode())) {
            if (stay.getArea() == null) {
                return null;
            }
            return stay.getArea().multiply(rule.getUnitPrice()).setScale(2, RoundingMode.HALF_UP);
        }
        return rule.getUnitPrice();
    }

    // ------------------------------------------------------------------
    // 物业端：手工补单与作废
    // ------------------------------------------------------------------
    @Transactional
    public Long createManual(Long operatorId, BillManualRequest request) {
        SysAccount owner = accountMapper.findById(request.getOwnerId());
        if (owner == null || !BizConst.Role.OWNER.equals(owner.getRole())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "指定的业主不存在");
        }
        Room room = roomMapper.findById(request.getRoomId());
        if (room == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "指定的房间不存在");
        }
        FeeType feeType = FeeType.of(request.getFeeType());
        if (feeType == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "费用类型不正确");
        }
        String period = requirePeriod(request.getPeriod());
        LocalDate dueDate = requireDate(request.getDueDate());
        if (billMapper.findByRoomFeePeriod(room.getId(), feeType.name(), period) != null) {
            throw new BusinessException(ResultCode.CONFLICT,
                    "该房间 " + period + " 的" + feeType.getLabel() + "账单已存在，请勿重复补单");
        }

        Bill bill = new Bill();
        bill.setBillNo("B" + LocalDateTime.now().format(STAMP) + randomDigits());
        bill.setOwnerId(owner.getId());
        bill.setRoomId(room.getId());
        bill.setFeeType(feeType.name());
        bill.setPeriod(period);
        bill.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        bill.setDueDate(dueDate);
        bill.setBillStatus(STATUS_PENDING);
        bill.setSource(SOURCE_MANUAL);
        bill.setRemark(request.getRemark());
        bill.setCreatedBy(operatorId);
        try {
            billMapper.insert(bill);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ResultCode.CONFLICT, "账单编号冲突，请重试");
        }
        operationLogMapper.insert(operatorId, MODULE_FINANCE, "CREATE_BILL", bill.getId(), "SUCCESS");
        return bill.getId();
    }

    /**
     * 作废账单：仅待缴账单可作废，已缴、退款中与已退款的账单都不允许作废。
     */
    @Transactional
    public void cancel(Long operatorId, Long id, String remark) {
        Bill bill = billMapper.findById(id);
        if (bill == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "账单不存在");
        }
        if (!STATUS_PENDING.equals(bill.getBillStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "只有待缴账单可以作废");
        }
        String reason = trim(remark);
        if (reason == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "作废原因不能为空");
        }
        if (billMapper.cancel(id, reason) != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "账单状态已变更，请刷新后重试");
        }
        operationLogMapper.insert(operatorId, MODULE_FINANCE, "CANCEL_BILL", id, "SUCCESS");
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------
    private void fillFeeTypeName(BillVO vo) {
        vo.setFeeTypeName(FeeType.labelOf(vo.getFeeType()));
    }

    /** 自动账单编号：B + 所属期 + 费用类型码 + 入住编号，与演示库的编号规则保持一致 */
    private String autoBillNo(String period, FeeType feeType, Long stayId) {
        return "B" + period.replace("-", "") + feeCode(feeType) + stayId;
    }

    private String feeCode(FeeType feeType) {
        switch (feeType) {
            case RENT:
                return "R";
            case PROPERTY:
                return "P";
            case DEPOSIT:
                return "D";
            case WATER:
                return "W";
            case ELECTRIC:
                return "E";
            case PARKING:
                return "K";
            default:
                return "X";
        }
    }

    private String randomDigits() {
        return String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000));
    }

    private String roomLabel(StayRoomVO stay) {
        return stay.getBuildingName() + "-" + stay.getRoomNumber();
    }

    private String requirePeriod(String text) {
        String value = text == null ? "" : text.trim();
        if (!value.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "费用所属期格式应为 yyyy-MM");
        }
        return value;
    }

    private LocalDate requireDate(String text) {
        String value = text == null ? "" : text.trim().replace("T", " ");
        if (value.length() > 10) {
            value = value.substring(0, 10);
        }
        try {
            return LocalDate.parse(value, DATE);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "日期格式应为 yyyy-MM-dd");
        }
    }

    private String trim(String text) {
        return text == null || text.trim().isEmpty() ? null : text.trim();
    }

    private long zero(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
