package com.apartment.access.mapper;

import com.apartment.access.entity.AccessPermission;
import com.apartment.access.vo.AccessPermissionVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 门禁权限（access_permission，D8）。
 * 确认入住时只建立 PENDING 记录，具体区域由管理员在门禁配置中分配。
 */
public interface AccessPermissionMapper {

    @Insert("INSERT INTO access_permission (stay_id, owner_id, access_scope, effective_at, permission_status) "
            + "VALUES (#{stayId}, #{ownerId}, '', NOW(), 'PENDING')")
    int insertPending(@Param("stayId") Long stayId, @Param("ownerId") Long ownerId);

    @Insert("INSERT INTO access_permission (stay_id, owner_id, access_scope, effective_at, expire_at, permission_status) "
            + "VALUES (#{stayId}, #{ownerId}, #{accessScope}, #{effectiveAt}, #{expireAt}, 'VALID')")
    int insertWithScope(@Param("stayId") Long stayId,
                        @Param("ownerId") Long ownerId,
                        @Param("accessScope") String accessScope,
                        @Param("effectiveAt") LocalDateTime effectiveAt,
                        @Param("expireAt") LocalDateTime expireAt);

    @Select("SELECT * FROM access_permission WHERE id = #{id}")
    AccessPermission findById(@Param("id") Long id);

    /**
     * 为已有 PENDING 记录补充区域与有效期，状态转为 VALID。
     */
    @Update("UPDATE access_permission SET access_scope = #{accessScope}, effective_at = #{effectiveAt}, "
            + "expire_at = #{expireAt}, permission_status = 'VALID' "
            + "WHERE id = #{id} AND permission_status = 'PENDING'")
    int activate(@Param("id") Long id,
                 @Param("accessScope") String accessScope,
                 @Param("effectiveAt") LocalDateTime effectiveAt,
                 @Param("expireAt") LocalDateTime expireAt);

    /**
     * 撤销单条授权：只有 PENDING / VALID 能被撤销，历史记录保留。
     */
    @Update("UPDATE access_permission SET permission_status = 'INVALID' "
            + "WHERE id = #{id} AND permission_status IN ('PENDING', 'VALID')")
    int revoke(@Param("id") Long id);

    /**
     * 退房办结时撤销该入住下的全部门禁授权。
     */
    @Update("UPDATE access_permission SET permission_status = 'INVALID' "
            + "WHERE stay_id = #{stayId} AND permission_status IN ('PENDING', 'VALID')")
    int invalidateByStay(@Param("stayId") Long stayId);

    @Select("SELECT COUNT(*) FROM access_permission WHERE stay_id = #{stayId} AND permission_status = 'VALID'")
    long countValidByStay(@Param("stayId") Long stayId);

    @Select("SELECT COUNT(*) FROM access_permission WHERE stay_id = #{stayId} "
            + "AND access_scope = #{accessScope} AND permission_status IN ('PENDING', 'VALID')")
    long countOpenByStayAndScope(@Param("stayId") Long stayId, @Param("accessScope") String accessScope);

    @Select("<script>"
            + "SELECT p.id, p.stay_id, p.owner_id, a.display_name AS owner_name, b.building_name, r.room_number, "
            + "       p.access_scope, ar.area_name, p.effective_at, p.expire_at, p.permission_status "
            + "FROM access_permission p "
            + "JOIN stay_record s ON s.id = p.stay_id "
            + "JOIN room r ON r.id = s.room_id "
            + "JOIN building b ON b.id = r.building_id "
            + "JOIN sys_account a ON a.id = p.owner_id "
            + "LEFT JOIN access_area ar ON ar.area_code = p.access_scope "
            + "WHERE 1 = 1 "
            + "<if test='ownerId != null'> AND p.owner_id = #{ownerId} </if>"
            + "<if test='stayId != null'> AND p.stay_id = #{stayId} </if>"
            + "<if test='permissionStatus != null and permissionStatus != \"\"'> AND p.permission_status = #{permissionStatus} </if>"
            + "ORDER BY p.permission_status, p.id DESC"
            + "</script>")
    List<AccessPermissionVO> listVO(@Param("ownerId") Long ownerId,
                                    @Param("stayId") Long stayId,
                                    @Param("permissionStatus") String permissionStatus);
}
