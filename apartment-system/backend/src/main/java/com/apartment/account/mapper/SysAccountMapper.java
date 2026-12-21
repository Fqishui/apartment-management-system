package com.apartment.account.mapper;

import com.apartment.account.entity.SysAccount;
import com.apartment.account.vo.AccountRowVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface SysAccountMapper {

    @Select("SELECT * FROM sys_account WHERE username = #{username}")
    SysAccount findByUsername(@Param("username") String username);

    @Select("SELECT * FROM sys_account WHERE id = #{id}")
    SysAccount findById(@Param("id") Long id);

    @Insert("INSERT INTO sys_account (username, password_hash, role, audit_status, account_status, display_name) "
            + "VALUES (#{username}, #{passwordHash}, #{role}, #{auditStatus}, #{accountStatus}, #{displayName})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysAccount account);

    @Update("UPDATE sys_account SET display_name = #{displayName}, avatar_path = #{avatarPath} WHERE id = #{id}")
    int updateDisplay(@Param("id") Long id,
                      @Param("displayName") String displayName,
                      @Param("avatarPath") String avatarPath);

    @Update("UPDATE sys_account SET password_hash = #{passwordHash} WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);

    @Update("UPDATE sys_account SET audit_status = #{auditStatus} WHERE id = #{id}")
    int updateAuditStatus(@Param("id") Long id, @Param("auditStatus") String auditStatus);

    @Update("UPDATE sys_account SET account_status = #{accountStatus} WHERE id = #{id}")
    int updateAccountStatus(@Param("id") Long id, @Param("accountStatus") String accountStatus);

    @Delete("DELETE FROM sys_account WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("<script>"
            + "SELECT COUNT(*) FROM housing_application WHERE owner_id = #{ownerId}"
            + "</script>")
    long countApplications(@Param("ownerId") Long ownerId);

    @Select("<script>"
            + "SELECT a.id, a.username, a.display_name, a.role, a.audit_status, a.account_status, a.created_at, "
            + "       p.real_name, p.phone, p.verify_status "
            + "FROM sys_account a LEFT JOIN resident_profile p ON p.owner_id = a.id "
            + "WHERE a.role = 'OWNER' "
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (a.username LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR p.phone LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "<if test=\"auditStatus != null and auditStatus != ''\">"
            + "  AND a.audit_status = #{auditStatus} "
            + "</if>"
            + "ORDER BY a.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<AccountRowVO> pageOwners(@Param("keyword") String keyword,
                                  @Param("auditStatus") String auditStatus,
                                  @Param("offset") int offset,
                                  @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM sys_account a LEFT JOIN resident_profile p ON p.owner_id = a.id "
            + "WHERE a.role = 'OWNER' "
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (a.username LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR p.phone LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "<if test=\"auditStatus != null and auditStatus != ''\">"
            + "  AND a.audit_status = #{auditStatus} "
            + "</if>"
            + "</script>")
    long countOwners(@Param("keyword") String keyword, @Param("auditStatus") String auditStatus);

    /**
     * 管理端账号列表：管理员、运营人员与业主统一查询，业主行通过档案表补充姓名与手机号。
     */
    @Select("<script>"
            + "SELECT a.id, a.username, a.display_name, a.role, a.audit_status, a.account_status, a.created_at, "
            + "       p.real_name, p.phone, p.verify_status "
            + "FROM sys_account a LEFT JOIN resident_profile p ON p.owner_id = a.id "
            + "WHERE 1 = 1 "
            + "<if test=\"role != null and role != ''\">AND a.role = #{role} </if>"
            + "<if test=\"auditStatus != null and auditStatus != ''\">AND a.audit_status = #{auditStatus} </if>"
            + "<if test=\"accountStatus != null and accountStatus != ''\">AND a.account_status = #{accountStatus} </if>"
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (a.username LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR p.phone LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "ORDER BY a.role, a.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<AccountRowVO> pageAccounts(@Param("keyword") String keyword,
                                    @Param("role") String role,
                                    @Param("auditStatus") String auditStatus,
                                    @Param("accountStatus") String accountStatus,
                                    @Param("offset") int offset,
                                    @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM sys_account a LEFT JOIN resident_profile p ON p.owner_id = a.id "
            + "WHERE 1 = 1 "
            + "<if test=\"role != null and role != ''\">AND a.role = #{role} </if>"
            + "<if test=\"auditStatus != null and auditStatus != ''\">AND a.audit_status = #{auditStatus} </if>"
            + "<if test=\"accountStatus != null and accountStatus != ''\">AND a.account_status = #{accountStatus} </if>"
            + "<if test=\"keyword != null and keyword != ''\">"
            + "  AND (a.username LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR a.display_name LIKE CONCAT('%', #{keyword}, '%') "
            + "       OR p.phone LIKE CONCAT('%', #{keyword}, '%')) "
            + "</if>"
            + "</script>")
    long countAccounts(@Param("keyword") String keyword,
                       @Param("role") String role,
                       @Param("auditStatus") String auditStatus,
                       @Param("accountStatus") String accountStatus);
}
