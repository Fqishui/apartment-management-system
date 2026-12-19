package com.apartment.resident.mapper;

import com.apartment.resident.entity.VisitorReservation;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface VisitorMapper {

    @Insert("INSERT INTO visitor_reservation (owner_id, stay_id, visitor_name, visitor_phone, "
            + "expected_arrive_at, visit_reason, record_status) "
            + "VALUES (#{ownerId}, #{stayId}, #{visitorName}, #{visitorPhone}, "
            + "#{expectedArriveAt}, #{visitReason}, 'SUBMITTED')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(VisitorReservation reservation);

    @Select("SELECT * FROM visitor_reservation WHERE id = #{id}")
    VisitorReservation findById(@Param("id") Long id);

    @Select("SELECT v.*, a.display_name AS owner_name, b.building_name, r.room_number "
            + "FROM visitor_reservation v "
            + "JOIN sys_account a ON a.id = v.owner_id "
            + "JOIN stay_record s ON s.id = v.stay_id "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE v.owner_id = #{ownerId} ORDER BY v.id DESC")
    List<VisitorReservation> listByOwner(@Param("ownerId") Long ownerId);

    @Select("<script>"
            + "SELECT v.*, a.display_name AS owner_name, b.building_name, r.room_number "
            + "FROM visitor_reservation v "
            + "JOIN sys_account a ON a.id = v.owner_id "
            + "JOIN stay_record s ON s.id = v.stay_id "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE 1 = 1 "
            + "<if test='recordStatus != null and recordStatus != \"\"'> AND v.record_status = #{recordStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (v.visitor_name LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR v.visitor_phone LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY v.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<VisitorReservation> pageForAdmin(@Param("recordStatus") String recordStatus,
                                          @Param("keyword") String keyword,
                                          @Param("offset") int offset,
                                          @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM visitor_reservation v JOIN sys_account a ON a.id = v.owner_id WHERE 1 = 1 "
            + "<if test='recordStatus != null and recordStatus != \"\"'> AND v.record_status = #{recordStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (v.visitor_name LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR v.visitor_phone LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "</script>")
    long countForAdmin(@Param("recordStatus") String recordStatus, @Param("keyword") String keyword);

    /**
     * 状态流转：只有待处理记录能被确认或取消。
     */
    @Update("UPDATE visitor_reservation SET record_status = #{target} "
            + "WHERE id = #{id} AND record_status = 'SUBMITTED'")
    int changeStatusFromSubmitted(@Param("id") Long id, @Param("target") String target);

    @Update("UPDATE visitor_reservation SET record_status = 'CANCELLED' "
            + "WHERE id = #{id} AND owner_id = #{ownerId} AND record_status = 'SUBMITTED'")
    int cancelByOwner(@Param("id") Long id, @Param("ownerId") Long ownerId);
}
