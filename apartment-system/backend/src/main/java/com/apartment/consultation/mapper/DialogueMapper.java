package com.apartment.consultation.mapper;

import com.apartment.consultation.entity.DialogueRecord;
import com.apartment.consultation.entity.DialogueSession;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 咨询会话（D13 归组）与对话记录（D13）。
 */
public interface DialogueMapper {

    @Insert("INSERT INTO dialogue_session (owner_id, session_title, session_status) "
            + "VALUES (#{ownerId}, #{sessionTitle}, 'ACTIVE')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSession(DialogueSession session);

    @Select("SELECT * FROM dialogue_session WHERE id = #{id}")
    DialogueSession findSession(@Param("id") Long id);

    @Select("SELECT * FROM dialogue_session WHERE owner_id = #{ownerId} ORDER BY updated_at DESC, id DESC")
    List<DialogueSession> listSessions(@Param("ownerId") Long ownerId);

    @Update("UPDATE dialogue_session SET updated_at = NOW() WHERE id = #{id}")
    int touchSession(@Param("id") Long id);

    @Update("UPDATE dialogue_session SET session_status = 'CLOSED' "
            + "WHERE id = #{id} AND owner_id = #{ownerId} AND session_status = 'ACTIVE'")
    int closeSession(@Param("id") Long id, @Param("ownerId") Long ownerId);

    @Insert("INSERT INTO dialogue_record (session_id, owner_id, question_text, answer_text, source_refs, process_result) "
            + "VALUES (#{sessionId}, #{ownerId}, #{questionText}, #{answerText}, #{sourceRefs}, #{processResult})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRecord(DialogueRecord record);

    @Select("SELECT * FROM dialogue_record WHERE session_id = #{sessionId} ORDER BY id")
    List<DialogueRecord> listRecords(@Param("sessionId") Long sessionId);

    /**
     * 管理端：未命中的问题，用于补充知识库。
     */
    @Select("<script>"
            + "SELECT d.*, sa.display_name AS owner_name FROM dialogue_record d "
            + "JOIN sys_account sa ON sa.id = d.owner_id "
            + "WHERE d.process_result = 'NO_MATCH' "
            + "<if test='keyword != null and keyword != \"\"'> AND d.question_text LIKE CONCAT('%', #{keyword}, '%') </if>"
            + "ORDER BY d.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<DialogueRecord> pageUnmatched(@Param("keyword") String keyword,
                                       @Param("offset") int offset,
                                       @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM dialogue_record d WHERE d.process_result = 'NO_MATCH' "
            + "<if test='keyword != null and keyword != \"\"'> AND d.question_text LIKE CONCAT('%', #{keyword}, '%') </if>"
            + "</script>")
    long countUnmatched(@Param("keyword") String keyword);
}
