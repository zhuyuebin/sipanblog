package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.BlogPostTagRelEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 博客文章与标签关联 Mapper
 */
@Mapper
public interface BlogPostTagRelMapper extends BaseMapper<BlogPostTagRelEntity> {
}
