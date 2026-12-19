package com.apartment.account.mapper;

import com.apartment.account.entity.ResidentProfile;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface ResidentProfileMapper {

    @Select("SELECT * FROM resident_profile WHERE owner_id = #{ownerId}")
    ResidentProfile findByOwnerId(@Param("ownerId") Long ownerId);

    @Insert("INSERT INTO resident_profile (owner_id, real_name, phone, verify_status) "
            + "VALUES (#{ownerId}, #{realName}, #{phone}, #{verifyStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ResidentProfile profile);

    @Update("UPDATE resident_profile SET real_name = #{realName}, phone = #{phone} WHERE owner_id = #{ownerId}")
    int updateBasic(@Param("ownerId") Long ownerId,
                    @Param("realName") String realName,
                    @Param("phone") String phone);

    @Update("UPDATE resident_profile SET verify_status = #{verifyStatus} WHERE owner_id = #{ownerId}")
    int updateVerifyStatus(@Param("ownerId") Long ownerId, @Param("verifyStatus") String verifyStatus);

    @Delete("DELETE FROM resident_profile WHERE owner_id = #{ownerId}")
    int deleteByOwnerId(@Param("ownerId") Long ownerId);
}
