package com.apartment.application.mapper;

import com.apartment.application.entity.HousingApplication;
import com.apartment.application.vo.ApplicationVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface ApplicationMapper {

    @Insert("INSERT INTO housing_application (application_type, owner_id, room_id, related_stay_id, "
            + "request_key, remark, application_status) VALUES (#{applicationType}, #{ownerId}, #{roomId}, "
            + "#{relatedStayId}, #{requestKey}, #{remark}, #{applicationStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(HousingApplication application);

    @Select("SELECT * FROM housing_application WHERE id = #{id}")
    HousingApplication findById(@Param("id") Long id);

    /**
     * 加行锁读取申请，确认入住 / 办结时使用。
     */
    @Select("SELECT * FROM housing_application WHERE id = #{id} FOR UPDATE")
    HousingApplication lockById(@Param("id") Long id);

    @Select("SELECT * FROM housing_application WHERE owner_id = #{ownerId} AND request_key = #{requestKey}")
    HousingApplication findByRequestKey(@Param("ownerId") Long ownerId,
                                        @Param("requestKey") String requestKey);

    @Select("SELECT COUNT(*) FROM housing_application WHERE owner_id = #{ownerId} AND related_stay_id = #{stayId} "
            + "AND application_type = 'CHECK_OUT' AND application_status IN ('SUBMITTED', 'APPROVED')")
    long countOpenCheckOut(@Param("ownerId") Long ownerId, @Param("stayId") Long stayId);

    /**
     * 状态流转使用条件更新，受影响行数必须为 1，避免并发下重复处理。
     */
    @Update("UPDATE housing_application SET application_status = #{target} "
            + "WHERE id = #{id} AND application_status = #{expected}")
    int changeStatus(@Param("id") Long id,
                     @Param("expected") String expected,
                     @Param("target") String target);

    @Select("<script>"
            + "SELECT a.id, a.application_type, a.owner_id, sa.display_name AS owner_name, a.room_id, "
            + "       b.building_name, r.room_number, a.related_stay_id, a.application_status, a.remark, "
            + "       a.submitted_at, a.updated_at "
            + "FROM housing_application a "
            + "JOIN sys_account sa ON sa.id = a.owner_id "
            + "JOIN room r ON r.id = a.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE a.owner_id = #{ownerId} "
            + "<if test='applicationStatus != null and applicationStatus != \"\"'> AND a.application_status = #{applicationStatus} </if>"
            + "<if test='applicationType != null and applicationType != \"\"'> AND a.application_type = #{applicationType} </if>"
            + "ORDER BY a.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<ApplicationVO> pageForOwner(@Param("ownerId") Long ownerId,
                                     @Param("applicationStatus") String applicationStatus,
                                     @Param("applicationType") String applicationType,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM housing_application a WHERE a.owner_id = #{ownerId} "
            + "<if test='applicationStatus != null and applicationStatus != \"\"'> AND a.application_status = #{applicationStatus} </if>"
            + "<if test='applicationType != null and applicationType != \"\"'> AND a.application_type = #{applicationType} </if>"
            + "</script>")
    long countForOwner(@Param("ownerId") Long ownerId,
                       @Param("applicationStatus") String applicationStatus,
                       @Param("applicationType") String applicationType);

    @Select("<script>"
            + "SELECT a.id, a.application_type, a.owner_id, sa.display_name AS owner_name, a.room_id, "
            + "       b.building_name, r.room_number, a.related_stay_id, a.application_status, a.remark, "
            + "       a.submitted_at, a.updated_at "
            + "FROM housing_application a "
            + "JOIN sys_account sa ON sa.id = a.owner_id "
            + "JOIN room r ON r.id = a.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE 1 = 1 "
            + "<if test='applicationStatus != null and applicationStatus != \"\"'> AND a.application_status = #{applicationStatus} </if>"
            + "<if test='applicationType != null and applicationType != \"\"'> AND a.application_type = #{applicationType} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (sa.display_name LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR r.room_number LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY a.application_status, a.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<ApplicationVO> pageForAdmin(@Param("applicationStatus") String applicationStatus,
                                     @Param("applicationType") String applicationType,
                                     @Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM housing_application a "
            + "JOIN sys_account sa ON sa.id = a.owner_id "
            + "JOIN room r ON r.id = a.room_id WHERE 1 = 1 "
            + "<if test='applicationStatus != null and applicationStatus != \"\"'> AND a.application_status = #{applicationStatus} </if>"
            + "<if test='applicationType != null and applicationType != \"\"'> AND a.application_type = #{applicationType} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (sa.display_name LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR r.room_number LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "</script>")
    long countForAdmin(@Param("applicationStatus") String applicationStatus,
                       @Param("applicationType") String applicationType,
                       @Param("keyword") String keyword);
}
