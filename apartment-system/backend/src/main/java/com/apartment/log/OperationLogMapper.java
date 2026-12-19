package com.apartment.log;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

/**
 * 后台操作日志（operation_log）：记录管理员动作与业务编号。
 */
public interface OperationLogMapper {

    @Insert("INSERT INTO operation_log (admin_id, biz_module, action_name, biz_id, process_result) "
            + "VALUES (#{adminId}, #{module}, #{action}, #{bizId}, #{result})")
    int insert(@Param("adminId") Long adminId,
               @Param("module") String module,
               @Param("action") String action,
               @Param("bizId") Long bizId,
               @Param("result") String result);
}
