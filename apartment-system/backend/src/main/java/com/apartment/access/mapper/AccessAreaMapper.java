package com.apartment.access.mapper;

import com.apartment.access.entity.AccessArea;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface AccessAreaMapper {

    @Select("SELECT * FROM access_area ORDER BY area_code")
    List<AccessArea> findAll();

    @Select("SELECT * FROM access_area WHERE id = #{id}")
    AccessArea findById(@Param("id") Long id);

    @Select("SELECT * FROM access_area WHERE area_code = #{areaCode}")
    AccessArea findByCode(@Param("areaCode") String areaCode);

    @Insert("INSERT INTO access_area (area_code, area_name, building_id, area_status) "
            + "VALUES (#{areaCode}, #{areaName}, #{buildingId}, #{areaStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AccessArea area);

    @Update("UPDATE access_area SET area_name = #{areaName}, area_status = #{areaStatus} WHERE id = #{id}")
    int update(AccessArea area);
}
