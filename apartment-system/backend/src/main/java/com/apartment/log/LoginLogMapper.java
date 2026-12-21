package com.apartment.log;

import com.apartment.log.vo.LoginLogVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 登录日志（login_log）：只记录登录标识与结果码，不记录口令。
 */
public interface LoginLogMapper {

    @Insert("INSERT INTO login_log (account_id, login_identifier, login_result, fail_reason_code) "
            + "VALUES (#{accountId}, #{identifier}, #{result}, #{reason})")
    int insert(@Param("accountId") Long accountId,
               @Param("identifier") String identifier,
               @Param("result") String result,
               @Param("reason") String reason);

    @Select("<script>"
            + "SELECT l.id, l.account_id, l.login_identifier, l.login_result, l.fail_reason_code, l.login_at, "
            + "       a.display_name, a.role "
            + "FROM login_log l LEFT JOIN sys_account a ON a.id = l.account_id "
            + "WHERE 1 = 1 "
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (l.login_identifier LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "<if test=\"result != null and result != ''\">AND l.login_result = #{result} </if>"
            + "ORDER BY l.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<LoginLogVO> pageLoginLogs(@Param("keyword") String keyword,
                                   @Param("result") String result,
                                   @Param("offset") int offset,
                                   @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM login_log l LEFT JOIN sys_account a ON a.id = l.account_id "
            + "WHERE 1 = 1 "
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (l.login_identifier LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "<if test=\"result != null and result != ''\">AND l.login_result = #{result} </if>"
            + "</script>")
    long countLoginLogs(@Param("keyword") String keyword, @Param("result") String result);

    /** 今日登录次数，result 为空表示成功与失败合计 */
    @Select("<script>"
            + "SELECT COUNT(*) FROM login_log WHERE login_at >= CURDATE() "
            + "<if test=\"result != null and result != ''\">AND login_result = #{result} </if>"
            + "</script>")
    long countToday(@Param("result") String result);
}
