package com.apartment.application.mapper;

import com.apartment.application.entity.ApprovalRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ApprovalMapper {

    @Insert("INSERT INTO approval_record (application_id, admin_id, process_stage, process_result, opinion) "
            + "VALUES (#{applicationId}, #{adminId}, #{processStage}, #{processResult}, #{opinion})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ApprovalRecord record);

    @Select("SELECT * FROM approval_record WHERE application_id = #{applicationId} ORDER BY processed_at, id")
    List<ApprovalRecord> listByApplication(@Param("applicationId") Long applicationId);

    /**
     * 同一申请、同一阶段只接受一次正式结果（与库里的联合唯一索引一致）。
     */
    @Select("SELECT COUNT(*) FROM approval_record WHERE application_id = #{applicationId} "
            + "AND process_stage = #{processStage}")
    long countByStage(@Param("applicationId") Long applicationId,
                      @Param("processStage") String processStage);
}
