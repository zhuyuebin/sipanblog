package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 博客评论 Mapper
 */
@Mapper
public interface BlogCommentMapper extends BaseMapper<BlogCommentEntity> {

}
