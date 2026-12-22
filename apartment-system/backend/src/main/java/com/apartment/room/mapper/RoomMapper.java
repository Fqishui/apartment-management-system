package com.apartment.room.mapper;

import com.apartment.room.entity.Room;
import com.apartment.room.vo.RoomVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface RoomMapper {

    @Select("SELECT * FROM room WHERE id = #{id}")
    Room findById(@Param("id") Long id);

    /**
     * 加行锁读取房间，用于确认入住 / 退房办结时重新校验占用。
     */
    @Select("SELECT * FROM room WHERE id = #{id} FOR UPDATE")
    Room lockById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM room WHERE building_id = #{buildingId} AND room_number = #{roomNumber}")
    long countByNumber(@Param("buildingId") Long buildingId, @Param("roomNumber") String roomNumber);

    @Insert("INSERT INTO room (building_id, room_number, layout_desc, use_status, public_desc) "
            + "VALUES (#{buildingId}, #{roomNumber}, #{layoutDesc}, #{useStatus}, #{publicDesc})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Room room);

    @Update("UPDATE room SET room_number = #{roomNumber}, layout_desc = #{layoutDesc}, "
            + "public_desc = #{publicDesc} WHERE id = #{id}")
    int update(Room room);

    /**
     * 启停房间：只允许在空置状态下停用，已入住必须先走退房流程。
     */
    @Update("UPDATE room SET use_status = #{useStatus} WHERE id = #{id} AND use_status = 'VACANT'")
    int changeStatusFromVacant(@Param("id") Long id, @Param("useStatus") String useStatus);

    @Delete("DELETE FROM room WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    /**
     * 条件更新：只有空置才能置为已入住，受影响行数必须为 1。
     */
    @Update("UPDATE room SET use_status = 'OCCUPIED' WHERE id = #{id} AND use_status = 'VACANT'")
    int markOccupied(@Param("id") Long id);

    /**
     * 条件更新：只有已入住才能释放为空置。
     */
    @Update("UPDATE room SET use_status = 'VACANT' WHERE id = #{id} AND use_status = 'OCCUPIED'")
    int markVacant(@Param("id") Long id);

    @Select("<script>"
            + "SELECT r.id, r.building_id, b.building_name, r.room_number, r.layout_desc, r.area, "
            + "r.monthly_rent AS monthlyRent, r.use_status, r.public_desc "
            + "FROM room r JOIN building b ON b.id = r.building_id "
            + "WHERE 1 = 1 "
            + "<if test='buildingId != null'> AND r.building_id = #{buildingId} </if>"
            + "<if test='useStatus != null and useStatus != \"\"'> AND r.use_status = #{useStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR r.layout_desc LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.building_code, r.room_number LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<RoomVO> pageForAdmin(@Param("buildingId") Long buildingId,
                              @Param("useStatus") String useStatus,
                              @Param("keyword") String keyword,
                              @Param("offset") int offset,
                              @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM room r "
            + "WHERE 1 = 1 "
            + "<if test='buildingId != null'> AND r.building_id = #{buildingId} </if>"
            + "<if test='useStatus != null and useStatus != \"\"'> AND r.use_status = #{useStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR r.layout_desc LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "</script>")
    long countForAdmin(@Param("buildingId") Long buildingId,
                       @Param("useStatus") String useStatus,
                       @Param("keyword") String keyword);

    /**
     * 业主房源：不展示停用房间，可按楼宇和使用状态筛选。
     */
    @Select("<script>"
            + "SELECT r.id, r.building_id, b.building_name, r.room_number, r.layout_desc, r.area, "
            + "r.monthly_rent AS monthlyRent, r.use_status, r.public_desc "
            + "FROM room r JOIN building b ON b.id = r.building_id "
            + "WHERE b.building_status = 'ENABLED' AND r.use_status &lt;&gt; 'DISABLED' "
            + "<if test='buildingId != null'> AND r.building_id = #{buildingId} </if>"
            + "<if test='useStatus != null and useStatus != \"\"'> AND r.use_status = #{useStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR r.layout_desc LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY b.building_code, r.room_number LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<RoomVO> pageForOwner(@Param("buildingId") Long buildingId,
                              @Param("useStatus") String useStatus,
                              @Param("keyword") String keyword,
                              @Param("offset") int offset,
                              @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM room r JOIN building b ON b.id = r.building_id "
            + "WHERE b.building_status = 'ENABLED' AND r.use_status &lt;&gt; 'DISABLED' "
            + "<if test='buildingId != null'> AND r.building_id = #{buildingId} </if>"
            + "<if test='useStatus != null and useStatus != \"\"'> AND r.use_status = #{useStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (r.room_number LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR r.layout_desc LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "</script>")
    long countForOwner(@Param("buildingId") Long buildingId,
                       @Param("useStatus") String useStatus,
                       @Param("keyword") String keyword);
}
