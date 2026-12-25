package com.whoamizq.codebbs.mapper;

import com.whoamizq.codebbs.model.CommunityTag;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommunityTagMapper {
    List<CommunityTag> selectAllOrdered();

    CommunityTag selectByName(@Param("name") String name);

    int insert(CommunityTag tag);

    int deleteById(@Param("id") Long id);
}
