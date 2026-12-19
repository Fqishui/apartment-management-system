package com.apartment.resident.mapper;

import com.apartment.resident.entity.VehicleRegistration;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface VehicleMapper {

    @Insert("INSERT INTO vehicle_registration (owner_id, stay_id, plate_number, vehicle_type, entry_at, record_status) "
            + "VALUES (#{ownerId}, #{stayId}, #{plateNumber}, #{vehicleType}, #{entryAt}, 'SUBMITTED')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(VehicleRegistration registration);

    @Select("SELECT * FROM vehicle_registration WHERE id = #{id}")
    VehicleRegistration findById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM vehicle_registration WHERE plate_number = #{plateNumber} "
            + "AND record_status IN ('SUBMITTED', 'CONFIRMED')")
    long countActiveByPlate(@Param("plateNumber") String plateNumber);

    @Select("SELECT v.*, a.display_name AS owner_name, b.building_name, r.room_number "
            + "FROM vehicle_registration v "
            + "JOIN sys_account a ON a.id = v.owner_id "
            + "JOIN stay_record s ON s.id = v.stay_id "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE v.owner_id = #{ownerId} ORDER BY v.id DESC")
    List<VehicleRegistration> listByOwner(@Param("ownerId") Long ownerId);

    @Select("<script>"
            + "SELECT v.*, a.display_name AS owner_name, b.building_name, r.room_number "
            + "FROM vehicle_registration v "
            + "JOIN sys_account a ON a.id = v.owner_id "
            + "JOIN stay_record s ON s.id = v.stay_id "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE 1 = 1 "
            + "<if test='recordStatus != null and recordStatus != \"\"'> AND v.record_status = #{recordStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (v.plate_number LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY v.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<VehicleRegistration> pageForAdmin(@Param("recordStatus") String recordStatus,
                                           @Param("keyword") String keyword,
                                           @Param("offset") int offset,
                                           @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM vehicle_registration v JOIN sys_account a ON a.id = v.owner_id WHERE 1 = 1 "
            + "<if test='recordStatus != null and recordStatus != \"\"'> AND v.record_status = #{recordStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (v.plate_number LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "</script>")
    long countForAdmin(@Param("recordStatus") String recordStatus, @Param("keyword") String keyword);

    @Update("UPDATE vehicle_registration SET record_status = #{target} "
            + "WHERE id = #{id} AND record_status = 'SUBMITTED'")
    int changeStatusFromSubmitted(@Param("id") Long id, @Param("target") String target);

    @Update("UPDATE vehicle_registration SET record_status = 'CANCELLED' "
            + "WHERE id = #{id} AND owner_id = #{ownerId} AND record_status = 'SUBMITTED'")
    int cancelByOwner(@Param("id") Long id, @Param("ownerId") Long ownerId);
}
