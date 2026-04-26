package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 统一用户认证索引 Mapper
 */
@Mapper
public interface SysAuthIndexMapper extends BaseMapper<SysAuthIndexEntity> {

    /**
     * 根据用户名/手机号/邮箱查询用户
     * @param account 账号（可以是用户名、手机号或邮箱）
     * @return 用户信息
     */
    SysAuthIndexEntity selectByAccount(@Param("account") String account);
}
