package com.apartment.application.mapper;

import com.apartment.application.vo.StayVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface StayQueryMapper {

    @Select("SELECT s.id, s.room_id, b.building_name, r.room_number, s.actual_checkin_at, "
            + "       s.actual_checkout_at, s.stay_status, v.voucher_status, v.voucher_code "
            + "FROM stay_record s "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "LEFT JOIN checkin_voucher v ON v.stay_id = s.id "
            + "WHERE s.id = #{stayId}")
    StayVO findVOById(@Param("stayId") Long stayId);

    @Select("<script>"
            + "SELECT s.id, s.room_id, b.building_name, r.room_number, s.actual_checkin_at, "
            + "       s.actual_checkout_at, s.stay_status, v.voucher_status, v.voucher_code "
            + "FROM stay_record s "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "LEFT JOIN checkin_voucher v ON v.stay_id = s.id "
            + "WHERE s.owner_id = #{ownerId} "
            + "<if test='stayStatus != null and stayStatus != \"\"'> AND s.stay_status = #{stayStatus} </if>"
            + "ORDER BY s.id DESC"
            + "</script>")
    List<StayVO> listVOByOwner(@Param("ownerId") Long ownerId,
                               @Param("stayStatus") String stayStatus);
}
