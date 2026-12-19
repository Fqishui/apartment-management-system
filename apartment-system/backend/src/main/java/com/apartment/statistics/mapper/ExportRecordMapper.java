package com.apartment.statistics.mapper;

import com.apartment.statistics.entity.ExportRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ExportRecordMapper {

    @Insert("INSERT INTO export_record (admin_id, stat_condition, data_scope, record_count, file_token, process_result) "
            + "VALUES (#{adminId}, #{statCondition}, #{dataScope}, #{recordCount}, #{fileToken}, #{processResult})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ExportRecord record);

    @Select("SELECT * FROM export_record WHERE admin_id = #{adminId} ORDER BY id DESC LIMIT #{offset}, #{pageSize}")
    List<ExportRecord> listByAdmin(@Param("adminId") Long adminId,
                                   @Param("offset") int offset,
                                   @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(*) FROM export_record WHERE admin_id = #{adminId}")
    long countByAdmin(@Param("adminId") Long adminId);

    @Select("SELECT COUNT(*) FROM export_record")
    long countAll();
}
