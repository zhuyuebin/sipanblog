package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.SysPermissionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统权限 Mapper
 */
@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermissionEntity> {

    /**
     * 根据角色 ID 查询权限列表
     * @param roleId 角色 ID
     * @return 权限列表
     */
    List<SysPermissionEntity> selectPermissionsByRoleId(@Param("roleId") String roleId);

    /**
     * 根据用户 ID 查询权限列表
     * @param userId 用户 ID
     * @return 权限列表
     */
    List<SysPermissionEntity> selectPermissionsByUserId(@Param("userId") String userId);
}
