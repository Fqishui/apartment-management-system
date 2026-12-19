package com.apartment.notice.mapper;

import com.apartment.notice.entity.Notice;
import com.apartment.notice.vo.NoticeVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface NoticeMapper {

    @Insert("INSERT INTO notice (title, content, publisher_id, publish_at, effective_at, expire_at, notice_status) "
            + "VALUES (#{title}, #{content}, #{publisherId}, #{publishAt}, #{effectiveAt}, #{expireAt}, #{noticeStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Notice notice);

    @Select("SELECT * FROM notice WHERE id = #{id}")
    Notice findById(@Param("id") Long id);

    @Update("UPDATE notice SET title = #{title}, content = #{content}, effective_at = #{effectiveAt}, "
            + "expire_at = #{expireAt} WHERE id = #{id}")
    int update(Notice notice);

    /**
     * 发布：只有草稿或已下线状态可以重新发布。
     */
    @Update("UPDATE notice SET notice_status = 'PUBLISHED', publish_at = NOW() "
            + "WHERE id = #{id} AND notice_status IN ('DRAFT', 'DISABLED')")
    int publish(@Param("id") Long id);

    @Update("UPDATE notice SET notice_status = 'DISABLED' WHERE id = #{id} AND notice_status = 'PUBLISHED'")
    int offline(@Param("id") Long id);

    @Delete("DELETE FROM notice WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("<script>"
            + "SELECT n.id, n.title, n.content, n.notice_status, sa.display_name AS publisher_name, "
            + "       n.publish_at, n.effective_at, n.expire_at, 0 AS read_flag "
            + "FROM notice n JOIN sys_account sa ON sa.id = n.publisher_id "
            + "WHERE 1 = 1 "
            + "<if test='title != null and title != \"\"'> AND n.title LIKE CONCAT('%', #{title}, '%') </if>"
            + "<if test='noticeStatus != null and noticeStatus != \"\"'> AND n.notice_status = #{noticeStatus} </if>"
            + "ORDER BY n.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<NoticeVO> pageForAdmin(@Param("title") String title,
                                @Param("noticeStatus") String noticeStatus,
                                @Param("offset") int offset,
                                @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM notice n WHERE 1 = 1 "
            + "<if test='title != null and title != \"\"'> AND n.title LIKE CONCAT('%', #{title}, '%') </if>"
            + "<if test='noticeStatus != null and noticeStatus != \"\"'> AND n.notice_status = #{noticeStatus} </if>"
            + "</script>")
    long countForAdmin(@Param("title") String title, @Param("noticeStatus") String noticeStatus);

    /**
     * 业主公告：只返回已发布且在生效期内的公告，并带出本人已读标识。
     */
    @Select("<script>"
            + "SELECT n.id, n.title, n.content, n.notice_status, sa.display_name AS publisher_name, "
            + "       n.publish_at, n.effective_at, n.expire_at, "
            + "       CASE WHEN nr.id IS NULL THEN 0 ELSE 1 END AS read_flag "
            + "FROM notice n "
            + "JOIN sys_account sa ON sa.id = n.publisher_id "
            + "LEFT JOIN notice_read nr ON nr.notice_id = n.id AND nr.owner_id = #{ownerId} "
            + "WHERE n.notice_status = 'PUBLISHED' AND n.effective_at &lt;= NOW() "
            + "  AND (n.expire_at IS NULL OR n.expire_at &gt;= NOW()) "
            + "ORDER BY n.publish_at DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<NoticeVO> pageForOwner(@Param("ownerId") Long ownerId,
                                @Param("offset") int offset,
                                @Param("pageSize") int pageSize);

    // 注意：这条没有 <script> 包裹，SQL 不经过 XML 解析，比较符直接写 <= >=
    @Select("SELECT COUNT(*) FROM notice n WHERE n.notice_status = 'PUBLISHED' "
            + "AND n.effective_at <= NOW() AND (n.expire_at IS NULL OR n.expire_at >= NOW())")
    long countForOwner();

    @Select("SELECT n.id, n.title, n.content, n.notice_status, sa.display_name AS publisher_name, "
            + "       n.publish_at, n.effective_at, n.expire_at, "
            + "       CASE WHEN nr.id IS NULL THEN 0 ELSE 1 END AS read_flag "
            + "FROM notice n JOIN sys_account sa ON sa.id = n.publisher_id "
            + "LEFT JOIN notice_read nr ON nr.notice_id = n.id AND nr.owner_id = #{ownerId} "
            + "WHERE n.id = #{id}")
    NoticeVO findVOById(@Param("id") Long id, @Param("ownerId") Long ownerId);

    /**
     * 阅读记录写入：同一公告同一业主只保留一条，重复查看只更新最近阅读时间。
     */
    @Insert("INSERT INTO notice_read (notice_id, owner_id, first_read_at, last_read_at) "
            + "VALUES (#{noticeId}, #{ownerId}, NOW(), NOW()) "
            + "ON DUPLICATE KEY UPDATE last_read_at = NOW()")
    int markRead(@Param("noticeId") Long noticeId, @Param("ownerId") Long ownerId);
}
