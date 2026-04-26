package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.BlogTagEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 博客标签 Mapper
 */
@Mapper
public interface BlogTagMapper extends BaseMapper<BlogTagEntity> {
}
