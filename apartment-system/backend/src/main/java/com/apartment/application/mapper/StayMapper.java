package com.apartment.application.mapper;

import com.apartment.application.entity.StayRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface StayMapper {

    @Insert("INSERT INTO stay_record (checkin_application_id, owner_id, room_id, actual_checkin_at, stay_status) "
            + "VALUES (#{checkinApplicationId}, #{ownerId}, #{roomId}, NOW(), #{stayStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(StayRecord stay);

    @Select("SELECT * FROM stay_record WHERE id = #{id}")
    StayRecord findById(@Param("id") Long id);

    @Select("SELECT * FROM stay_record WHERE id = #{id} FOR UPDATE")
    StayRecord lockById(@Param("id") Long id);

    @Select("SELECT * FROM stay_record WHERE checkin_application_id = #{applicationId}")
    StayRecord findByCheckinApplication(@Param("applicationId") Long applicationId);

    /**
     * 房间当前是否已有有效入住，用于确认入住前的冲突检查。
     */
    @Select("SELECT * FROM stay_record WHERE room_id = #{roomId} AND stay_status = 'ACTIVE' LIMIT 1")
    StayRecord findActiveByRoom(@Param("roomId") Long roomId);

    @Select("SELECT * FROM stay_record WHERE owner_id = #{ownerId} AND stay_status = 'ACTIVE' ORDER BY id DESC")
    List<StayRecord> listActiveByOwner(@Param("ownerId") Long ownerId);

    @Select("SELECT * FROM stay_record WHERE owner_id = #{ownerId} ORDER BY id DESC")
    List<StayRecord> listByOwner(@Param("ownerId") Long ownerId);

    /**
     * 关闭入住记录，只有有效状态才允许关闭。
     */
    @Update("UPDATE stay_record SET stay_status = 'CLOSED', actual_checkout_at = NOW() "
            + "WHERE id = #{id} AND stay_status = 'ACTIVE'")
    int closeStay(@Param("id") Long id);
}
