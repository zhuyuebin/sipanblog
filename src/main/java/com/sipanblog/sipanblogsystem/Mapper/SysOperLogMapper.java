package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.SysOperLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统操作日志 Mapper
 */
@Mapper
public interface SysOperLogMapper extends BaseMapper<SysOperLogEntity> {
}
