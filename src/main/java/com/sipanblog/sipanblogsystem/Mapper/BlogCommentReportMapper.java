package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentReportEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 博客评论举报 Mapper 接口
 */
@Mapper
public interface BlogCommentReportMapper extends BaseMapper<BlogCommentReportEntity> {
}
