package com.apartment.log;

import com.apartment.log.vo.OperationLogVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 后台操作日志（operation_log）：记录管理员与运营人员动作及业务编号。
 */
public interface OperationLogMapper {

    @Insert("INSERT INTO operation_log (admin_id, biz_module, action_name, biz_id, process_result) "
            + "VALUES (#{adminId}, #{module}, #{action}, #{bizId}, #{result})")
    int insert(@Param("adminId") Long adminId,
               @Param("module") String module,
               @Param("action") String action,
               @Param("bizId") Long bizId,
               @Param("result") String result);

    @Select("<script>"
            + "SELECT o.id, o.admin_id, o.biz_module, o.action_name, o.biz_id, o.process_result, o.operated_at, "
            + "       a.display_name AS operator_name, a.role AS operator_role "
            + "FROM operation_log o LEFT JOIN sys_account a ON a.id = o.admin_id "
            + "WHERE 1 = 1 "
            + "<if test=\"module != null and module != ''\">AND o.biz_module = #{module} </if>"
            + "<if test=\"result != null and result != ''\">AND o.process_result = #{result} </if>"
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (o.action_name LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "ORDER BY o.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<OperationLogVO> pageOperationLogs(@Param("module") String module,
                                           @Param("result") String result,
                                           @Param("keyword") String keyword,
                                           @Param("offset") int offset,
                                           @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM operation_log o LEFT JOIN sys_account a ON a.id = o.admin_id "
            + "WHERE 1 = 1 "
            + "<if test=\"module != null and module != ''\">AND o.biz_module = #{module} </if>"
            + "<if test=\"result != null and result != ''\">AND o.process_result = #{result} </if>"
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (o.action_name LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "</script>")
    long countOperationLogs(@Param("module") String module,
                            @Param("result") String result,
                            @Param("keyword") String keyword);

    /** 今日操作日志条数 */
    @Select("SELECT COUNT(*) FROM operation_log WHERE operated_at >= CURDATE()")
    long countToday();
}
