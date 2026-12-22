package com.apartment.finance;

import com.apartment.account.mapper.SysAccountMapper;
import com.apartment.finance.dto.BillGenerateRequest;
import com.apartment.finance.entity.Bill;
import com.apartment.finance.entity.FeeRule;
import com.apartment.finance.mapper.BillMapper;
import com.apartment.finance.mapper.FeeRuleMapper;
import com.apartment.finance.service.BillService;
import com.apartment.finance.vo.GenerateResultVO;
import com.apartment.finance.vo.StayRoomVO;
import com.apartment.log.OperationLogMapper;
import com.apartment.room.mapper.RoomMapper;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 收费标准优先级测试（ROOM > BUILDING > GLOBAL），全部基于 Mockito，不启动 Spring、不连数据库。
 * <p>
 * 优先级本身由 FeeRuleMapper.findMatched 的 SQL 排序实现，因此测试分两层：
 * 1. 用反射校验该 SQL 仍保留「启用过滤 + 房间 > 楼宇 > 全局」的排序契约；
 * 2. 用内存规则表模拟 findMatched 的匹配结果，校验 BillService 取到的单价/计费方式真的落到了账单金额上。
 */
@ExtendWith(MockitoExtension.class)
class FeeRulePriorityTest {

    private static final String PERIOD = "2026-12";
    private static final String DUE_DATE = "2026-12-10";
    private static final long BUILDING_ID = 2L;
    private static final long ROOM_ID = 1L;
    private static final long OTHER_BUILDING_ID = 9L;

    @Mock
    private BillMapper billMapper;

    @Mock
    private FeeRuleMapper feeRuleMapper;

    @Mock
    private RoomMapper roomMapper;

    @Mock
    private SysAccountMapper accountMapper;

    @Mock
    private OperationLogMapper operationLogMapper;

    private BillService billService;

    @BeforeEach
    void setUp() {
        billService = new BillService(billMapper, feeRuleMapper, roomMapper, accountMapper, operationLogMapper);
    }

    // ------------------------------------------------------------------
    // 用例
    // ------------------------------------------------------------------

    @Test
    @DisplayName("同时存在全局/楼宇/房间规则时选中房间规则")
    void pickRoomRuleWhenAllScopesExist() {
        FeeRule global = rule(1L, "GLOBAL", null, null, "8.00", "BY_AREA");
        FeeRule building = rule(2L, "BUILDING", BUILDING_ID, null, "5.00", "BY_AREA");
        FeeRule room = rule(3L, "ROOM", BUILDING_ID, ROOM_ID, "3.50", "BY_AREA");

        GenerateResultVO result = generate(global, building, room);

        // 房间规则 3.50 元/㎡ × 建筑面积 50 ㎡ = 175.00
        Bill propertyBill = singlePropertyBill();
        assertEquals(3L, propertyBill.getFeeRuleId());
        assertEquals(new BigDecimal("175.00"), propertyBill.getAmount());
        // 匹配时按费用类型 + 楼宇 + 房间调用，参数齐全才能让 SQL 命中房间规则
        verify(feeRuleMapper).findMatched(eq("PROPERTY"), eq(BUILDING_ID), eq(ROOM_ID));
        assertEquals(2, result.getGenerated());
        assertEquals(0, result.getMissingCount());
    }

    @Test
    @DisplayName("只有全局与楼宇规则时选中楼宇规则")
    void pickBuildingRuleWhenRoomScopeMissing() {
        FeeRule global = rule(1L, "GLOBAL", null, null, "8.00", "BY_AREA");
        FeeRule building = rule(2L, "BUILDING", BUILDING_ID, null, "5.00", "BY_AREA");

        generate(global, building);

        // 楼宇规则 5.00 元/㎡ × 50 ㎡ = 250.00
        Bill propertyBill = singlePropertyBill();
        assertEquals(2L, propertyBill.getFeeRuleId());
        assertEquals(new BigDecimal("250.00"), propertyBill.getAmount());
    }

    @Test
    @DisplayName("楼宇规则不匹配当前楼宇时回落到全局规则")
    void fallbackToGlobalWhenBuildingMismatch() {
        FeeRule global = rule(1L, "GLOBAL", null, null, "8.00", "BY_AREA");
        FeeRule otherBuilding = rule(4L, "BUILDING", OTHER_BUILDING_ID, null, "9.00", "BY_AREA");

        generate(global, otherBuilding);

        // 其他楼宇的规则不生效，回落全局 8.00 元/㎡ × 50 ㎡ = 400.00
        Bill propertyBill = singlePropertyBill();
        assertEquals(1L, propertyBill.getFeeRuleId());
        assertEquals(new BigDecimal("400.00"), propertyBill.getAmount());
    }

    @Test
    @DisplayName("只有全局规则时选中全局规则并按固定金额计费")
    void pickGlobalRuleWhenOnlyGlobalExists() {
        FeeRule global = rule(1L, "GLOBAL", null, null, "300.00", "FIXED");

        generate(global);

        // 固定金额计费不看面积，直接取单价 300.00
        Bill propertyBill = singlePropertyBill();
        assertEquals(1L, propertyBill.getFeeRuleId());
        assertEquals(new BigDecimal("300.00"), propertyBill.getAmount());
    }

    @Test
    @DisplayName("没有任何启用规则时不生成物业费账单并记入缺失清单")
    void returnNullWhenNoEnabledRule() {
        // 已停用的房间规则不参与匹配，等价于一条可用规则都没有
        FeeRule disabledRoom = rule(3L, "ROOM", BUILDING_ID, ROOM_ID, "3.50", "BY_AREA");
        disabledRoom.setEnabled(false);

        GenerateResultVO result = generate(disabledRoom);

        assertNull(matchInRules(new FeeRule[] { disabledRoom }, "PROPERTY", BUILDING_ID, ROOM_ID));
        // 只有房租能开出来，物业费因缺收费标准跳过
        assertEquals(1, result.getGenerated());
        assertEquals(1, result.getMissingCount());
        assertTrue(result.getMissingRooms().get(0).contains("缺少物业费收费标准"));
        List<Bill> bills = insertedBills();
        assertEquals(1, bills.size());
        assertEquals("RENT", bills.get(0).getFeeType());
    }

    @Test
    @DisplayName("匹配 SQL 保留启用过滤与房间>楼宇>全局的排序契约")
    void mapperSqlKeepsPriorityOrder() throws Exception {
        Method method = FeeRuleMapper.class.getMethod("findMatched", String.class, Long.class, Long.class);
        Select select = method.getAnnotation(Select.class);
        assertNotNull(select, "findMatched 应为注解式 SQL");
        String sql = String.join(" ", select.value());
        assertTrue(sql.contains("enabled = 1"), "只应匹配启用的规则");
        assertTrue(sql.contains("scope_type = 'GLOBAL'"), "全局规则参与兜底匹配");
        assertTrue(sql.contains("ORDER BY CASE scope_type WHEN 'ROOM' THEN 1 WHEN 'BUILDING' THEN 2 ELSE 3 END"),
                "优先级应为 ROOM > BUILDING > GLOBAL");
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    /**
     * 固定一条在住记录：建筑面积 50 ㎡、月租金 2000，便于按面积算金额。
     */
    private StayRoomVO stay() {
        StayRoomVO stay = new StayRoomVO();
        stay.setStayId(11L);
        stay.setOwnerId(4L);
        stay.setRoomId(ROOM_ID);
        stay.setBuildingId(BUILDING_ID);
        stay.setBuildingName("A 栋");
        stay.setRoomNumber("A101");
        stay.setArea(new BigDecimal("50"));
        stay.setMonthlyRent(new BigDecimal("2000.00"));
        return stay;
    }

    private FeeRule rule(Long id, String scopeType, Long buildingId, Long roomId, String unitPrice, String calcMode) {
        FeeRule rule = new FeeRule();
        rule.setId(id);
        rule.setFeeType("PROPERTY");
        rule.setName(scopeType + " 物业费");
        rule.setScopeType(scopeType);
        rule.setBuildingId(buildingId);
        rule.setRoomId(roomId);
        rule.setUnitPrice(new BigDecimal(unitPrice));
        rule.setCalcMode(calcMode);
        rule.setEnabled(true);
        return rule;
    }

    /**
     * 执行一次批量开单：用给定规则表模拟 findMatched 的返回，账单写入按成功处理。
     */
    private GenerateResultVO generate(FeeRule... rules) {
        when(billMapper.listActiveStays()).thenReturn(List.of(stay()));
        when(billMapper.findByRoomFeePeriod(anyLong(), anyString(), anyString())).thenReturn(null);
        when(billMapper.insert(any(Bill.class))).thenReturn(1);
        when(feeRuleMapper.findMatched(anyString(), any(), any()))
                .thenAnswer(invocation -> matchInRules(rules,
                        invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2)));

        BillGenerateRequest request = new BillGenerateRequest();
        request.setPeriod(PERIOD);
        request.setDueDate(DUE_DATE);
        return billService.generate(1L, request);
    }

    /**
     * 内存版规则匹配，与 FeeRuleMapper.findMatched 的 SQL 保持一致：只看启用规则，房间 > 楼宇 > 全局。
     */
    private FeeRule matchInRules(FeeRule[] rules, String feeType, Long buildingId, Long roomId) {
        for (String scopeType : new String[] { "ROOM", "BUILDING", "GLOBAL" }) {
            for (FeeRule rule : rules) {
                if (!Boolean.TRUE.equals(rule.getEnabled())
                        || !feeType.equals(rule.getFeeType())
                        || !scopeType.equals(rule.getScopeType())) {
                    continue;
                }
                if ("ROOM".equals(scopeType) && !roomId.equals(rule.getRoomId())) {
                    continue;
                }
                if ("BUILDING".equals(scopeType) && !buildingId.equals(rule.getBuildingId())) {
                    continue;
                }
                return rule;
            }
        }
        return null;
    }

    private List<Bill> insertedBills() {
        ArgumentCaptor<Bill> captor = ArgumentCaptor.forClass(Bill.class);
        verify(billMapper, atLeastOnce()).insert(captor.capture());
        return captor.getAllValues();
    }

    /**
     * 取唯一一条物业费账单，用于断言所选规则的编号与金额。
     */
    private Bill singlePropertyBill() {
        Bill found = null;
        for (Bill bill : insertedBills()) {
            if ("PROPERTY".equals(bill.getFeeType())) {
                found = bill;
            }
        }
        assertNotNull(found, "未生成物业费账单");
        return found;
    }
}
