package com.apartment.finance.mapper;

import com.apartment.finance.entity.RefundRecord;
import com.apartment.finance.entity.RefundRequest;
import com.apartment.finance.vo.RefundVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 退款申请（refund_request）与退款流水（refund_record）。
 * 申请 request_key 唯一、流水 request_id 唯一，重复提交由唯一键兜底。
 * 审批流转一律使用条件更新，受影响行数为 0 说明已被并发处理。
 */
public interface RefundMapper {

    /** 退款视图公用列：业主端列表、物业端列表与管理端列表共用，避免多处重复维护字段 */
    String REFUND_SELECT = "SELECT rq.id, rq.request_no, rq.bill_id, rq.owner_id, rq.amount, rq.reason, "
            + "       rq.request_status, rq.audit_remark, rq.audited_at, rq.created_at AS applied_at, "
            + "       b.bill_no, b.fee_type, b.period, "
            + "       sa.display_name AS owner_name, bld.building_name, rm.room_number, "
            + "       rr.refund_no, rr.refunded_at "
            + "FROM refund_request rq "
            + "JOIN bill b ON b.id = rq.bill_id "
            + "JOIN sys_account sa ON sa.id = rq.owner_id "
            + "JOIN room rm ON rm.id = b.room_id "
            + "JOIN building bld ON bld.id = rm.building_id "
            + "LEFT JOIN refund_record rr ON rr.request_id = rq.id ";

    @Insert("INSERT INTO refund_request (request_no, bill_id, owner_id, payment_order_id, amount, reason, "
            + "request_status, request_key) "
            + "VALUES (#{requestNo}, #{billId}, #{ownerId}, #{paymentOrderId}, #{amount}, #{reason}, "
            + "#{requestStatus}, #{requestKey})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRequest(RefundRequest request);

    @Select("SELECT * FROM refund_request WHERE id = #{id}")
    RefundRequest findById(@Param("id") Long id);

    @Select("SELECT * FROM refund_request WHERE request_key = #{requestKey}")
    RefundRequest findByRequestKey(@Param("requestKey") String requestKey);

    /** 同一账单是否已有待审批的申请 */
    @Select("SELECT COUNT(*) FROM refund_request WHERE bill_id = #{billId} AND request_status = 'PENDING'")
    long countPending(@Param("billId") Long billId);

    /** 原支付订单：退款流水溯源用，取该账单最近的已支付订单 */
    @Select("SELECT id FROM payment_order WHERE bill_id = #{billId} AND order_status = 'PAID' "
            + "ORDER BY id DESC LIMIT 1")
    Long findPaidOrderId(@Param("billId") Long billId);

    /** 审批通过：仅待审批可置为通过 */
    @Update("UPDATE refund_request SET request_status = 'APPROVED', operator_id = #{operatorId}, "
            + "audited_at = #{auditedAt} WHERE id = #{id} AND request_status = 'PENDING'")
    int approveRequest(@Param("id") Long id,
                       @Param("operatorId") Long operatorId,
                       @Param("auditedAt") LocalDateTime auditedAt);

    /** 驳回申请：仅待审批可置为驳回，并记录审批意见 */
    @Update("UPDATE refund_request SET request_status = 'REJECTED', operator_id = #{operatorId}, "
            + "audit_remark = #{remark}, audited_at = #{auditedAt} WHERE id = #{id} AND request_status = 'PENDING'")
    int rejectRequest(@Param("id") Long id,
                      @Param("operatorId") Long operatorId,
                      @Param("remark") String remark,
                      @Param("auditedAt") LocalDateTime auditedAt);

    @Insert("INSERT INTO refund_record (refund_no, request_id, bill_id, owner_id, amount, refund_method, "
            + "refunded_at, operator_id, remark) "
            + "VALUES (#{refundNo}, #{requestId}, #{billId}, #{ownerId}, #{amount}, #{refundMethod}, "
            + "#{refundedAt}, #{operatorId}, #{remark})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRecord(RefundRecord record);

    // ------------------------------------------------------------------
    // 业主端
    // ------------------------------------------------------------------
    @Select(REFUND_SELECT
            + "WHERE rq.owner_id = #{ownerId} ORDER BY rq.created_at DESC, rq.id DESC LIMIT #{offset}, #{pageSize}")
    List<RefundVO> pageForOwner(@Param("ownerId") Long ownerId,
                                @Param("offset") int offset,
                                @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(*) FROM refund_request WHERE owner_id = #{ownerId}")
    long countForOwner(@Param("ownerId") Long ownerId);

    // ------------------------------------------------------------------
    // 物业端 / 管理端
    // ------------------------------------------------------------------
    @Select("<script>"
            + REFUND_SELECT
            + "WHERE 1 = 1 "
            + "<if test='status != null and status != \"\"'> AND rq.request_status = #{status} </if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + "  AND (rq.request_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR b.bill_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR rm.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR sa.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "ORDER BY rq.created_at DESC, rq.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<RefundVO> pageForAny(@Param("status") String status,
                              @Param("keyword") String keyword,
                              @Param("offset") int offset,
                              @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM refund_request rq "
            + "JOIN bill b ON b.id = rq.bill_id "
            + "JOIN room rm ON rm.id = b.room_id "
            + "JOIN sys_account sa ON sa.id = rq.owner_id "
            + "WHERE 1 = 1 "
            + "<if test='status != null and status != \"\"'> AND rq.request_status = #{status} </if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + "  AND (rq.request_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR b.bill_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR rm.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR sa.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "</script>")
    long countForAny(@Param("status") String status,
                     @Param("keyword") String keyword);
}
