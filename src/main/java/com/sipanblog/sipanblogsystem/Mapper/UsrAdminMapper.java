package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.UsrAdminEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 管理员用户详情 Mapper
 */
@Mapper
public interface UsrAdminMapper extends BaseMapper<UsrAdminEntity> {
}
