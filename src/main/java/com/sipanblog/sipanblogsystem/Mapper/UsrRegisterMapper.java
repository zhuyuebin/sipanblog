package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.UsrRegisterEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 注册用户详情 Mapper
 */
@Mapper
public interface UsrRegisterMapper extends BaseMapper<UsrRegisterEntity> {
}
