package com.apartment.finance.mapper;

import com.apartment.finance.entity.Bill;
import com.apartment.finance.vo.BillSummaryVO;
import com.apartment.finance.vo.BillVO;
import com.apartment.finance.vo.FinanceOverviewVO;
import com.apartment.finance.vo.StayRoomVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 账单（bill）：逾期一律按 due_date 与当天动态判定，不在表中存冗余状态。
 */
public interface BillMapper {

    @Insert("INSERT INTO bill (bill_no, owner_id, room_id, stay_id, fee_type, fee_rule_id, period, amount, "
            + "due_date, bill_status, source, remark, created_by) "
            + "VALUES (#{billNo}, #{ownerId}, #{roomId}, #{stayId}, #{feeType}, #{feeRuleId}, #{period}, #{amount}, "
            + "#{dueDate}, #{billStatus}, #{source}, #{remark}, #{createdBy})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Bill bill);

    @Select("SELECT * FROM bill WHERE id = #{id}")
    Bill findById(@Param("id") Long id);

    /** 唯一性预检：同一房间同一费用类型同一所属期只能有一张账单（含已作废） */
    @Select("SELECT * FROM bill WHERE room_id = #{roomId} AND fee_type = #{feeType} AND period = #{period}")
    Bill findByRoomFeePeriod(@Param("roomId") Long roomId,
                             @Param("feeType") String feeType,
                             @Param("period") String period);

    /** 按入住记录查某类费用的最新账单，退房时用于定位押金账单 */
    @Select("SELECT * FROM bill WHERE stay_id = #{stayId} AND fee_type = #{feeType} ORDER BY id DESC LIMIT 1")
    Bill findByStayFeeType(@Param("stayId") Long stayId, @Param("feeType") String feeType);

    /**
     * 退房办结时批量作废该入住下仍未缴的账单。
     * 只命中 PENDING，已缴、退款中、已退款的账单不会被改动。
     */
    @Update("UPDATE bill SET bill_status = 'CANCELLED', "
            + "remark = LEFT(CONCAT(IFNULL(CONCAT(remark, '；'), ''), '退房办结自动作废'), 255) "
            + "WHERE stay_id = #{stayId} AND bill_status = 'PENDING'")
    int cancelPendingByStay(@Param("stayId") Long stayId);

    /** 入住确认时按入住记录取开单所需信息（业主、房间、楼栋、面积、月租金） */
    @Select("SELECT s.id AS stayId, s.owner_id AS ownerId, s.room_id AS roomId, "
            + "r.building_id AS buildingId, r.area AS area, r.monthly_rent AS monthlyRent, "
            + "b.building_name AS buildingName, r.room_number AS roomNumber "
            + "FROM stay_record s "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE s.id = #{stayId}")
    StayRoomVO findStayRoom(@Param("stayId") Long stayId);

    /**
     * 缴清账单：条件更新，只有待缴状态才能置为已缴，受影响行数用于判定是否并发重复缴费。
     */
    @Update("UPDATE bill SET bill_status = 'PAID', paid_at = NOW() WHERE id = #{id} AND bill_status = 'PENDING'")
    int markPaid(@Param("id") Long id);

    /**
     * 作废账单：仅待缴可作废，作废原因追加到备注，保留原有备注内容。
     * 已缴与已退款的账单不会被命中，因此退款完成后的账单不可能被作废。
     */
    @Update("UPDATE bill SET bill_status = 'CANCELLED', "
            + "remark = LEFT(CONCAT(IFNULL(CONCAT(remark, '；'), ''), '作废原因：', #{remark}), 255) "
            + "WHERE id = #{id} AND bill_status = 'PENDING'")
    int cancel(@Param("id") Long id, @Param("remark") String remark);

    /**
     * 申请退款：仅已缴清账单可置为退款中，受影响行数为 0 说明状态已变更或已有退款在途。
     */
    @Update("UPDATE bill SET bill_status = 'REFUNDING' WHERE id = #{id} AND bill_status = 'PAID'")
    int markRefunding(@Param("id") Long id);

    /**
     * 退款完成：退款中 -> 已退款（终态），同时记录退款时间。
     */
    @Update("UPDATE bill SET bill_status = 'REFUNDED', refunded_at = #{refundedAt} "
            + "WHERE id = #{id} AND bill_status = 'REFUNDING'")
    int markRefunded(@Param("id") Long id, @Param("refundedAt") LocalDateTime refundedAt);

    /**
     * 驳回退款：退款中 -> 已缴清，账单重新回到 PAID，可以再次申请退款。
     */
    @Update("UPDATE bill SET bill_status = 'PAID' WHERE id = #{id} AND bill_status = 'REFUNDING'")
    int markPaidBack(@Param("id") Long id);

    // ------------------------------------------------------------------
    // 业主端
    // ------------------------------------------------------------------
    @Select("<script>"
            + "SELECT b.id, b.bill_no, b.fee_type, b.period, b.amount, b.due_date, b.bill_status, "
            + "       CASE WHEN b.bill_status = 'PENDING' AND b.due_date &lt; CURDATE() THEN 1 ELSE 0 END AS overdue, "
            + "       b.room_id, bld.building_name, r.room_number, b.refunded_at "
            + "FROM bill b "
            + "JOIN room r ON r.id = b.room_id "
            + "JOIN building bld ON bld.id = r.building_id "
            + "WHERE b.owner_id = #{ownerId} "
            + "<if test='status != null and status != \"\"'> AND b.bill_status = #{status} </if>"
            + "<if test='feeType != null and feeType != \"\"'> AND b.fee_type = #{feeType} </if>"
            + "ORDER BY b.period DESC, b.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<BillVO> pageForOwner(@Param("ownerId") Long ownerId,
                              @Param("status") String status,
                              @Param("feeType") String feeType,
                              @Param("offset") int offset,
                              @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM bill b WHERE b.owner_id = #{ownerId} "
            + "<if test='status != null and status != \"\"'> AND b.bill_status = #{status} </if>"
            + "<if test='feeType != null and feeType != \"\"'> AND b.fee_type = #{feeType} </if>"
            + "</script>")
    long countForOwner(@Param("ownerId") Long ownerId,
                       @Param("status") String status,
                       @Param("feeType") String feeType);

    /** 业主账单详情（不含动态条件，故直接写比较符） */
    @Select("SELECT b.id, b.bill_no, b.owner_id, sa.display_name AS owner_name, b.fee_type, b.period, b.amount, "
            + "       b.due_date, b.bill_status, "
            + "       CASE WHEN b.bill_status = 'PENDING' AND b.due_date < CURDATE() THEN 1 ELSE 0 END AS overdue, "
            + "       b.room_id, b.stay_id, b.fee_rule_id, bld.building_name, r.room_number, "
            + "       b.source, b.remark, b.paid_at, b.refunded_at, b.created_at "
            + "FROM bill b "
            + "JOIN room r ON r.id = b.room_id "
            + "JOIN building bld ON bld.id = r.building_id "
            + "JOIN sys_account sa ON sa.id = b.owner_id "
            + "WHERE b.id = #{id}")
    BillVO findVOById(@Param("id") Long id);

    /** 业主概况：待缴 / 逾期 / 本年已缴 */
    @Select("SELECT IFNULL(SUM(b.bill_status = 'PENDING'), 0) AS pending_count, "
            + "       IFNULL(SUM(CASE WHEN b.bill_status = 'PENDING' THEN b.amount ELSE 0 END), 0) AS pending_amount, "
            + "       IFNULL(SUM(b.bill_status = 'PENDING' AND b.due_date < CURDATE()), 0) AS overdue_count, "
            + "       IFNULL(SUM(CASE WHEN b.bill_status = 'PENDING' AND b.due_date < CURDATE() "
            + "                       THEN b.amount ELSE 0 END), 0) AS overdue_amount, "
            + "       IFNULL(SUM(b.bill_status = 'PAID' AND YEAR(b.paid_at) = YEAR(CURDATE())), 0) AS paid_count, "
            + "       IFNULL(SUM(CASE WHEN b.bill_status = 'PAID' AND YEAR(b.paid_at) = YEAR(CURDATE()) "
            + "                       THEN b.amount ELSE 0 END), 0) AS paid_amount "
            + "FROM bill b WHERE b.owner_id = #{ownerId}")
    BillSummaryVO ownerSummary(@Param("ownerId") Long ownerId);

    // ------------------------------------------------------------------
    // 物业端 / 管理端
    // ------------------------------------------------------------------
    @Select("<script>"
            + "SELECT b.id, b.bill_no, b.owner_id, sa.display_name AS owner_name, b.fee_type, b.period, b.amount, "
            + "       b.due_date, b.bill_status, "
            + "       CASE WHEN b.bill_status = 'PENDING' AND b.due_date &lt; CURDATE() THEN 1 ELSE 0 END AS overdue, "
            + "       b.room_id, bld.building_name, r.room_number, b.source, b.paid_at, b.refunded_at, b.created_at "
            + "FROM bill b "
            + "JOIN room r ON r.id = b.room_id "
            + "JOIN building bld ON bld.id = r.building_id "
            + "JOIN sys_account sa ON sa.id = b.owner_id "
            + "WHERE 1 = 1 "
            + "<if test='keyword != null and keyword != \"\"'>"
            + "  AND (b.bill_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR sa.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "<if test='status != null and status != \"\"'> AND b.bill_status = #{status} </if>"
            + "<if test='feeType != null and feeType != \"\"'> AND b.fee_type = #{feeType} </if>"
            + "<if test='period != null and period != \"\"'> AND b.period = #{period} </if>"
            + "ORDER BY b.period DESC, b.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<BillVO> pageForAdmin(@Param("keyword") String keyword,
                              @Param("status") String status,
                              @Param("feeType") String feeType,
                              @Param("period") String period,
                              @Param("offset") int offset,
                              @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM bill b "
            + "JOIN room r ON r.id = b.room_id "
            + "JOIN sys_account sa ON sa.id = b.owner_id "
            + "WHERE 1 = 1 "
            + "<if test='keyword != null and keyword != \"\"'>"
            + "  AND (b.bill_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR sa.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "<if test='status != null and status != \"\"'> AND b.bill_status = #{status} </if>"
            + "<if test='feeType != null and feeType != \"\"'> AND b.fee_type = #{feeType} </if>"
            + "<if test='period != null and period != \"\"'> AND b.period = #{period} </if>"
            + "</script>")
    long countForAdmin(@Param("keyword") String keyword,
                       @Param("status") String status,
                       @Param("feeType") String feeType,
                       @Param("period") String period);

    /**
     * 管理端收费概况：总应收 / 实收 / 待缴 / 逾期 / 本月实收 / 已退款。
     * 实收只统计 PAID，退款中与已退款的账单不计入实收。
     */
    @Select("SELECT IFNULL(SUM(CASE WHEN bill_status <> 'CANCELLED' THEN amount ELSE 0 END), 0) AS total_receivable, "
            + "       IFNULL(SUM(CASE WHEN bill_status = 'PAID' THEN amount ELSE 0 END), 0) AS total_received, "
            + "       IFNULL(SUM(bill_status = 'PENDING'), 0) AS pending_count, "
            + "       IFNULL(SUM(CASE WHEN bill_status = 'PENDING' THEN amount ELSE 0 END), 0) AS pending_amount, "
            + "       IFNULL(SUM(bill_status = 'PENDING' AND due_date < CURDATE()), 0) AS overdue_count, "
            + "       IFNULL(SUM(CASE WHEN bill_status = 'PENDING' AND due_date < CURDATE() THEN amount ELSE 0 END), 0) "
            + "              AS overdue_amount, "
            + "       IFNULL(SUM(CASE WHEN bill_status = 'PAID' "
            + "                       AND paid_at >= DATE_FORMAT(CURDATE(), '%Y-%m-01') THEN amount ELSE 0 END), 0) "
            + "              AS month_received, "
            + "       IFNULL(SUM(CASE WHEN bill_status = 'REFUNDED' THEN amount ELSE 0 END), 0) AS refunded_amount, "
            + "       IFNULL(SUM(bill_status = 'REFUNDED'), 0) AS refunded_count "
            + "FROM bill")
    FinanceOverviewVO adminOverview();

    /**
     * 批量开单数据源：在住记录 + 房间计费要素。
     */
    @Select("SELECT s.id AS stay_id, s.owner_id, s.room_id, r.building_id, b.building_name, r.room_number, "
            + "       r.area, r.monthly_rent "
            + "FROM stay_record s "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE s.stay_status = 'ACTIVE' "
            + "ORDER BY b.building_code, r.room_number")
    List<StayRoomVO> listActiveStays();
}
