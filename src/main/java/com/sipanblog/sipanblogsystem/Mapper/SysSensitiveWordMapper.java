package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.SysSensitiveWordEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 敏感词配置 Mapper 接口
 */
@Mapper
public interface SysSensitiveWordMapper extends BaseMapper<SysSensitiveWordEntity> {
}
