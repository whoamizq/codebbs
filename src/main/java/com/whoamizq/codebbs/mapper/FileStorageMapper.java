package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.FileStorage;
import org.apache.ibatis.annotations.Param;

public interface FileStorageMapper {

    int insert(FileStorage fileStorage);

    FileStorage selectById(@Param("id") String id);
}
