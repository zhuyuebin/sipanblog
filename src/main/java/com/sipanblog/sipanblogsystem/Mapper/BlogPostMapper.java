package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.BlogPostEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 博客文章 Mapper
 */
@Mapper
public interface BlogPostMapper extends BaseMapper<BlogPostEntity> {
}
