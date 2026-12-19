package com.apartment.consultation.mapper;

import com.apartment.consultation.entity.ConsultationKnowledge;
import com.apartment.consultation.entity.KnowledgeCategory;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 知识分类（D12 分类）与咨询知识（D12）。
 */
public interface KnowledgeMapper {

    @Select("SELECT * FROM knowledge_category ORDER BY display_order, id")
    List<KnowledgeCategory> listCategories();

    @Select("SELECT * FROM knowledge_category WHERE id = #{id}")
    KnowledgeCategory findCategoryById(@Param("id") Long id);

    @Insert("INSERT INTO knowledge_category (category_code, category_name, display_order, category_status) "
            + "VALUES (#{categoryCode}, #{categoryName}, #{displayOrder}, #{categoryStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertCategory(KnowledgeCategory category);

    @Update("UPDATE knowledge_category SET category_name = #{categoryName}, display_order = #{displayOrder}, "
            + "category_status = #{categoryStatus} WHERE id = #{id}")
    int updateCategory(KnowledgeCategory category);

    @Select("<script>"
            + "SELECT k.*, c.category_name FROM consultation_knowledge k "
            + "JOIN knowledge_category c ON c.id = k.category_id "
            + "WHERE 1 = 1 "
            + "<if test='categoryId != null'> AND k.category_id = #{categoryId} </if>"
            + "<if test='validStatus != null and validStatus != \"\"'> AND k.valid_status = #{validStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (k.standard_question LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR k.keywords LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "ORDER BY k.id DESC LIMIT #{offset}, #{pageSize}"
            + "</script>")
    List<ConsultationKnowledge> page(@Param("categoryId") Long categoryId,
                                     @Param("validStatus") String validStatus,
                                     @Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);

    @Select("<script>"
            + "SELECT COUNT(*) FROM consultation_knowledge k WHERE 1 = 1 "
            + "<if test='categoryId != null'> AND k.category_id = #{categoryId} </if>"
            + "<if test='validStatus != null and validStatus != \"\"'> AND k.valid_status = #{validStatus} </if>"
            + "<if test='keyword != null and keyword != \"\"'> AND (k.standard_question LIKE CONCAT('%', #{keyword}, '%') "
            + "  OR k.keywords LIKE CONCAT('%', #{keyword}, '%')) </if>"
            + "</script>")
    long countPage(@Param("categoryId") Long categoryId,
                   @Param("validStatus") String validStatus,
                   @Param("keyword") String keyword);

    @Select("SELECT k.*, c.category_name FROM consultation_knowledge k "
            + "JOIN knowledge_category c ON c.id = k.category_id WHERE k.id = #{id}")
    ConsultationKnowledge findById(@Param("id") Long id);

    /**
     * 检索用：只取生效分类下启用的知识条目。
     */
    @Select("SELECT k.*, c.category_name FROM consultation_knowledge k "
            + "JOIN knowledge_category c ON c.id = k.category_id "
            + "WHERE k.valid_status = 'ENABLED' AND c.category_status = 'ENABLED' ORDER BY k.id")
    List<ConsultationKnowledge> listEnabled();

    @Insert("INSERT INTO consultation_knowledge (category_id, standard_question, keywords, answer_text, "
            + "apply_scope, valid_status) VALUES (#{categoryId}, #{standardQuestion}, #{keywords}, "
            + "#{answerText}, #{applyScope}, #{validStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ConsultationKnowledge knowledge);

    @Update("UPDATE consultation_knowledge SET category_id = #{categoryId}, standard_question = #{standardQuestion}, "
            + "keywords = #{keywords}, answer_text = #{answerText}, apply_scope = #{applyScope}, "
            + "valid_status = #{validStatus} WHERE id = #{id}")
    int update(ConsultationKnowledge knowledge);

    @Update("UPDATE consultation_knowledge SET valid_status = #{validStatus} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("validStatus") String validStatus);

    @Delete("DELETE FROM consultation_knowledge WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
