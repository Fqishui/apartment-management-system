package com.apartment.recommendation.mapper;

import com.apartment.recommendation.dto.RoomCandidate;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 智能推荐数据访问：只读查询，不写库，也不改动现有业务表。
 */
public interface RecommendationMapper {

    /**
     * 候选房源：空置 + 所属楼宇启用，并排除仍存在 ACTIVE 入住记录的房间。
     * 后者用于兜底两步退房流程中的中间状态，避免把“已办结待释放”的房间推荐出去。
     */
    @Select("SELECT r.id AS roomId, r.building_id AS buildingId, b.building_code AS buildingCode, "
            + "b.building_name AS buildingName, r.room_number AS roomNumber, r.layout_desc AS layoutDesc, "
            + "r.area AS area, r.monthly_rent AS monthlyRent, "
            + "r.public_desc AS publicDesc, b.address_desc AS addressDesc "
            + "FROM room r JOIN building b ON b.id = r.building_id "
            + "WHERE r.use_status = 'VACANT' AND b.building_status = 'ENABLED' "
            + "AND NOT EXISTS (SELECT 1 FROM stay_record s WHERE s.room_id = r.id AND s.stay_status = 'ACTIVE') "
            + "ORDER BY b.building_code, r.room_number")
    List<RoomCandidate> findCandidates();

    /** 户型下拉候选：直接取房源表中的户型说明，由业务层截取“/”前的户型部分 */
    @Select("SELECT DISTINCT layout_desc FROM room "
            + "WHERE layout_desc IS NOT NULL AND layout_desc <> '' ORDER BY layout_desc")
    List<String> listLayoutDesc();
}
