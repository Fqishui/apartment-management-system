package com.apartment.room.mapper;

import com.apartment.room.entity.Building;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface BuildingMapper {

    @Select("SELECT * FROM building ORDER BY building_code")
    List<Building> findAll();

    @Select("SELECT * FROM building WHERE id = #{id}")
    Building findById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM building WHERE building_code = #{code}")
    long countByCode(@Param("code") String code);

    @Select("SELECT COUNT(*) FROM room WHERE building_id = #{buildingId}")
    long countRooms(@Param("buildingId") Long buildingId);

    @Insert("INSERT INTO building (building_code, building_name, address_desc, building_status) "
            + "VALUES (#{buildingCode}, #{buildingName}, #{addressDesc}, #{buildingStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Building building);

    @Update("UPDATE building SET building_name = #{buildingName}, address_desc = #{addressDesc}, "
            + "building_status = #{buildingStatus} WHERE id = #{id}")
    int update(Building building);

    @Delete("DELETE FROM building WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
