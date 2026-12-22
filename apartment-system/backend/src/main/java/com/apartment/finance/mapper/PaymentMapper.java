package com.apartment.finance.mapper;

import com.apartment.finance.entity.PaymentOrder;
import com.apartment.finance.entity.PaymentRecord;
import com.apartment.finance.vo.PaymentRecordVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付订单（payment_order）与缴费流水（payment_record）。
 * 订单 request_key 唯一、流水 order_id 唯一，重复提交由唯一键兜底。
 */
public interface PaymentMapper {

    /** 流水视图公用列：列表与凭证详情共用，避免三处重复维护字段 */
    String RECORD_SELECT = "SELECT pr.record_no, pr.owner_id, pr.amount, pr.pay_method, pr.paid_at, pr.remark, "
            + "       o.order_no, o.channel, b.bill_no, b.fee_type, b.period, b.due_date, b.bill_status, "
            + "       sa.display_name AS owner_name, bld.building_name, r.room_number, "
            + "       op.display_name AS operator_name "
            + "FROM payment_record pr "
            + "JOIN payment_order o ON o.id = pr.order_id "
            + "JOIN bill b ON b.id = pr.bill_id "
            + "JOIN sys_account sa ON sa.id = pr.owner_id "
            + "JOIN room r ON r.id = b.room_id "
            + "JOIN building bld ON bld.id = r.building_id "
            + "LEFT JOIN sys_account op ON op.id = pr.operator_id ";

    @Insert("INSERT INTO payment_order (order_no, bill_id, owner_id, amount, channel, order_status, request_key, paid_at) "
            + "VALUES (#{orderNo}, #{billId}, #{ownerId}, #{amount}, #{channel}, #{orderStatus}, #{requestKey}, #{paidAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertOrder(PaymentOrder order);

    @Select("SELECT * FROM payment_order WHERE order_no = #{orderNo}")
    PaymentOrder findOrderByNo(@Param("orderNo") String orderNo);

    @Select("SELECT * FROM payment_order WHERE id = #{id}")
    PaymentOrder findById(@Param("id") Long id);

    /** 超时未支付的支付宝订单，供定时关单任务使用 */
    @Select("SELECT * FROM payment_order WHERE channel = 'ALIPAY' AND order_status = 'CREATED' "
            + "AND created_at < #{deadline} ORDER BY id ASC LIMIT 200")
    List<PaymentOrder> findExpiredAlipay(@Param("deadline") LocalDateTime deadline);

    @Update("UPDATE payment_order SET order_status = 'CLOSED' WHERE id = #{id} AND order_status = 'CREATED'")
    int closeOrder(@Param("id") Long id);

    @Select("SELECT * FROM payment_order WHERE request_key = #{requestKey}")
    PaymentOrder findOrderByRequestKey(@Param("requestKey") String requestKey);

    /** 同一账单未支付的订单复用，保证前端重复点击只生成一个订单 */
    @Select("SELECT * FROM payment_order WHERE bill_id = #{billId} AND order_status = 'CREATED' "
            + "ORDER BY id DESC LIMIT 1")
    PaymentOrder findCreatedOrderByBill(@Param("billId") Long billId);

    @Update("UPDATE payment_order SET order_status = 'PAID', paid_at = #{paidAt} "
            + "WHERE id = #{id} AND order_status = 'CREATED'")
    int markOrderPaid(@Param("id") Long id, @Param("paidAt") LocalDateTime paidAt);

    @Insert("INSERT INTO payment_record (order_id, bill_id, owner_id, amount, record_no, pay_method, paid_at, "
            + "operator_id, remark) "
            + "VALUES (#{orderId}, #{billId}, #{ownerId}, #{amount}, #{recordNo}, #{payMethod}, #{paidAt}, "
            + "#{operatorId}, #{remark})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRecord(PaymentRecord record);

    @Select(RECORD_SELECT + "WHERE pr.record_no = #{recordNo}")
    PaymentRecordVO findRecordByNo(@Param("recordNo") String recordNo);

    @Select(RECORD_SELECT
            + "WHERE pr.owner_id = #{ownerId} ORDER BY pr.paid_at DESC, pr.id DESC LIMIT #{offset}, #{pageSize}")
    List<PaymentRecordVO> pageForOwner(@Param("ownerId") Long ownerId,
                                       @Param("offset") int offset,
                                       @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(*) FROM payment_record WHERE owner_id = #{ownerId}")
    long countForOwner(@Param("ownerId") Long ownerId);

    @Select("<script>"
            + RECORD_SELECT
            + "WHERE 1 = 1 "
            + "<if test='keyword != null and keyword != \"\"'>"
            + "  AND (pr.record_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR b.bill_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR sa.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "ORDER BY pr.paid_at DESC, pr.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<PaymentRecordVO> pageForAny(@Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM payment_record pr "
            + "JOIN bill b ON b.id = pr.bill_id "
            + "JOIN room r ON r.id = b.room_id "
            + "JOIN sys_account sa ON sa.id = pr.owner_id "
            + "WHERE 1 = 1 "
            + "<if test='keyword != null and keyword != \"\"'>"
            + "  AND (pr.record_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR b.bill_no LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR sa.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "</script>")
    long countForAny(@Param("keyword") String keyword);
}
