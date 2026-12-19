package com.apartment.application.mapper;

import com.apartment.application.vo.ApplicationVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ApplicationQueryMapper {

    @Select("SELECT a.id, a.application_type, a.owner_id, sa.display_name AS owner_name, a.room_id, "
            + "       b.building_name, r.room_number, a.related_stay_id, a.application_status, a.remark, "
            + "       a.submitted_at, a.updated_at "
            + "FROM housing_application a "
            + "JOIN sys_account sa ON sa.id = a.owner_id "
            + "JOIN room r ON r.id = a.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE a.id = #{id}")
    ApplicationVO findVOById(@Param("id") Long id);
}
