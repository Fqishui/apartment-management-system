package com.apartment.statistics.mapper;

import com.apartment.statistics.vo.BuildingStatVO;
import com.apartment.statistics.vo.OverviewVO;
import com.apartment.statistics.vo.TrendPointVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface StatisticsMapper {

    /**
     * 房间使用状态概况（与统计区间无关，反映当前存量）。
     */
    @Select("SELECT COUNT(*) AS total_rooms, "
            + "IFNULL(SUM(use_status = 'VACANT'), 0) AS vacant_rooms, "
            + "IFNULL(SUM(use_status = 'OCCUPIED'), 0) AS occupied_rooms, "
            + "IFNULL(SUM(use_status = 'DISABLED'), 0) AS disabled_rooms "
            + "FROM room")
    OverviewVO roomOverview();

    @Select("SELECT COUNT(*) AS applications, "
            + "IFNULL(SUM(application_status = 'SUBMITTED'), 0) AS pending_applications "
            + "FROM housing_application WHERE submitted_at >= #{start} AND submitted_at < #{end}")
    OverviewVO applicationOverview(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("SELECT COUNT(*) FROM stay_record "
            + "WHERE actual_checkin_at >= #{start} AND actual_checkin_at < #{end}")
    int countCheckIn(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("SELECT COUNT(*) FROM stay_record WHERE actual_checkout_at IS NOT NULL "
            + "AND actual_checkout_at >= #{start} AND actual_checkout_at < #{end}")
    int countCheckOut(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 楼宇维度入住情况。
     */
    @Select("SELECT b.building_name, COUNT(r.id) AS total_rooms, "
            + "IFNULL(SUM(r.use_status = 'OCCUPIED'), 0) AS occupied_rooms "
            + "FROM building b LEFT JOIN room r ON r.building_id = b.id "
            + "GROUP BY b.id, b.building_name, b.building_code ORDER BY b.building_code")
    List<BuildingStatVO> buildingStats();

    /**
     * 申请趋势：按提交日期分组。
     */
    @Select("SELECT DATE_FORMAT(submitted_at, '%Y-%m-%d') AS stat_date, COUNT(*) AS submitted, "
            + "IFNULL(SUM(application_status IN ('APPROVED', 'COMPLETED')), 0) AS approved, "
            + "IFNULL(SUM(application_status = 'COMPLETED'), 0) AS completed "
            + "FROM housing_application WHERE submitted_at >= #{start} AND submitted_at < #{end} "
            + "GROUP BY stat_date ORDER BY stat_date")
    List<TrendPointVO> applicationTrend(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end);

    /**
     * 导出用的申请明细。
     */
    @Select("SELECT a.id AS app_id, a.application_type AS app_type, sa.display_name AS owner_name, "
            + "b.building_name AS building_name, r.room_number AS room_number, "
            + "a.application_status AS app_status, a.submitted_at AS submitted_at "
            + "FROM housing_application a "
            + "JOIN sys_account sa ON sa.id = a.owner_id "
            + "JOIN room r ON r.id = a.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "WHERE a.submitted_at >= #{start} AND a.submitted_at < #{end} "
            + "ORDER BY a.id")
    List<Map<String, Object>> applicationRows(@Param("start") LocalDateTime start,
                                              @Param("end") LocalDateTime end);
}
