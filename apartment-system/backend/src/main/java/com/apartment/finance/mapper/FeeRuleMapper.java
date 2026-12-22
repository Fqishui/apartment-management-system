package com.apartment.finance.mapper;

import com.apartment.finance.entity.FeeRule;
import com.apartment.finance.vo.FeeRuleVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 收费标准（fee_rule）：规则匹配顺序 房间 > 楼宇 > 全局。
 */
public interface FeeRuleMapper {

    @Select("SELECT * FROM fee_rule WHERE id = #{id}")
    FeeRule findById(@Param("id") Long id);

    @Select("<script>"
            + "SELECT f.id, f.fee_type, f.name, f.scope_type, f.building_id, b.building_name, "
            + "       f.room_id, r.room_number, f.unit_price, f.calc_mode, f.enabled, f.remark, f.updated_at "
            + "FROM fee_rule f "
            + "LEFT JOIN building b ON b.id = f.building_id "
            + "LEFT JOIN room r ON r.id = f.room_id "
            + "WHERE 1 = 1 "
            + "<if test='feeType != null and feeType != \"\"'> AND f.fee_type = #{feeType} </if>"
            + "ORDER BY f.fee_type, f.scope_type, f.id"
            + "</script>")
    List<FeeRuleVO> findAll(@Param("feeType") String feeType);

    @Insert("INSERT INTO fee_rule (fee_type, name, scope_type, building_id, room_id, unit_price, calc_mode, enabled, remark) "
            + "VALUES (#{feeType}, #{name}, #{scopeType}, #{buildingId}, #{roomId}, #{unitPrice}, #{calcMode}, #{enabled}, #{remark})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(FeeRule rule);

    @Update("UPDATE fee_rule SET fee_type = #{feeType}, name = #{name}, scope_type = #{scopeType}, "
            + "building_id = #{buildingId}, room_id = #{roomId}, unit_price = #{unitPrice}, "
            + "calc_mode = #{calcMode}, enabled = #{enabled}, remark = #{remark} WHERE id = #{id}")
    int update(FeeRule rule);

    @Update("UPDATE fee_rule SET enabled = #{enabled} WHERE id = #{id}")
    int updateEnabled(@Param("id") Long id, @Param("enabled") boolean enabled);

    /**
     * 按适用范围匹配唯一一条启用规则：房间最优先，其次楼宇，最后全局。
     */
    @Select("SELECT * FROM fee_rule WHERE fee_type = #{feeType} AND enabled = 1 "
            + "AND ((scope_type = 'ROOM' AND room_id = #{roomId}) "
            + "  OR (scope_type = 'BUILDING' AND building_id = #{buildingId}) "
            + "  OR scope_type = 'GLOBAL') "
            + "ORDER BY CASE scope_type WHEN 'ROOM' THEN 1 WHEN 'BUILDING' THEN 2 ELSE 3 END, id LIMIT 1")
    FeeRule findMatched(@Param("feeType") String feeType,
                        @Param("buildingId") Long buildingId,
                        @Param("roomId") Long roomId);
}
