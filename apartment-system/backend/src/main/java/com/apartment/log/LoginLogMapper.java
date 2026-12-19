package com.apartment.log;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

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
}
