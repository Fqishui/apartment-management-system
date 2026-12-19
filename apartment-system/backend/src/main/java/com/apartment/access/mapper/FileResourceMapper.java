package com.apartment.access.mapper;

import com.apartment.access.entity.FileResource;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface FileResourceMapper {

    @Insert("INSERT INTO file_resource (file_key, owner_id, file_purpose, original_name, storage_path, file_status) "
            + "VALUES (#{fileKey}, #{ownerId}, #{filePurpose}, #{originalName}, #{storagePath}, 'VALID')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(FileResource file);

    @Select("SELECT * FROM file_resource WHERE file_key = #{fileKey}")
    FileResource findByKey(@Param("fileKey") String fileKey);
}
