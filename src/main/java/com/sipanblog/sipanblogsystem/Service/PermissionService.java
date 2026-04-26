package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysPermissionEntity;
import com.sipanblog.sipanblogsystem.Entity.SysRoleEntity;
import com.sipanblog.sipanblogsystem.Entity.SysUserRoleRelEntity;
import com.sipanblog.sipanblogsystem.Entity.SysRolePermissionRelEntity;
import com.sipanblog.sipanblogsystem.Mapper.SysPermissionMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysRoleMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysUserRoleRelMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysRolePermissionRelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 权限管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {

 private final SysRoleMapper sysRoleMapper;
 private final SysPermissionMapper sysPermissionMapper;
 private final SysUserRoleRelMapper sysUserRoleRelMapper;
 private final SysRolePermissionRelMapper sysRolePermissionRelMapper;

   /**
    * 获取用户角色列表
    * @param userId 用户 ID
    * @return 角色编码列表
    */
 public List<String> getUserRoles(String userId) {
       // 查询用户关联的角色
      LambdaQueryWrapper<SysUserRoleRelEntity> relWrapper= new LambdaQueryWrapper<>();
     relWrapper.eq(SysUserRoleRelEntity::getUserId, userId);
      
      List<SysUserRoleRelEntity> rels;
      try {
          rels = sysUserRoleRelMapper.selectList(relWrapper);
      } catch (Exception e) {
          log.error("查询用户角色关联失败，userId: {}", userId, e);
          return new ArrayList<>();
      }
      
      if (rels == null || rels.isEmpty()) {
        return new ArrayList<>();
      }
      
      // 获取角色 ID 列表
      List<String> roleIds = rels.stream()
            .map(SysUserRoleRelEntity::getRoleId)
            .collect(Collectors.toList());
      
      try {
          // 查询角色信息
          LambdaQueryWrapper<SysRoleEntity> roleWrapper = new LambdaQueryWrapper<>();
          roleWrapper.in(SysRoleEntity::getId, roleIds);
          List<SysRoleEntity> roles = sysRoleMapper.selectList(roleWrapper);
          
          if (roles == null || roles.isEmpty()) {
              return new ArrayList<>();
          }
          
          // 返回角色编码列表
        return roles.stream()
                .map(SysRoleEntity::getRoleCode)
                .collect(Collectors.toList());
      } catch (Exception e) {
          log.error("查询角色信息失败，roleIds: {}", roleIds, e);
          return new ArrayList<>();
      }
   }

   /**
    * 获取用户权限列表
    * @param userId 用户 ID
    * @return 权限编码列表
    */
 public List<String> getUserPermissions(String userId) {
       // 获取用户角色
      List<String> roleCodes = getUserRoles(userId);
      
      if (roleCodes.isEmpty()) {
        return new ArrayList<>();
      }
      
      try {
          // 查询角色 ID 列表
          LambdaQueryWrapper<SysRoleEntity> roleWrapper = new LambdaQueryWrapper<>();
          roleWrapper.in(SysRoleEntity::getRoleCode, roleCodes);
          List<SysRoleEntity> roles = sysRoleMapper.selectList(roleWrapper);
          
          List<String> roleIds = roles.stream()
                .map(SysRoleEntity::getId)
                .collect(Collectors.toList());
          
          if (roleIds.isEmpty()) {
            return new ArrayList<>();
          }
          
          // 查询角色权限关联
          LambdaQueryWrapper<SysRolePermissionRelEntity> relWrapper = new LambdaQueryWrapper<>();
         relWrapper.in(SysRolePermissionRelEntity::getRoleId, roleIds);
          List<SysRolePermissionRelEntity> rels = sysRolePermissionRelMapper.selectList(relWrapper);
          
          if (rels.isEmpty()) {
            return new ArrayList<>();
          }
          
          // 获取权限 ID 列表
          List<String> permissionIds = rels.stream()
                .map(SysRolePermissionRelEntity::getPermissionId)
                .collect(Collectors.toList());
          
          // 查询权限信息
          LambdaQueryWrapper<SysPermissionEntity> permissionWrapper= new LambdaQueryWrapper<>();
          permissionWrapper.in(SysPermissionEntity::getId, permissionIds);
          List<SysPermissionEntity> permissions = sysPermissionMapper.selectList(permissionWrapper);
          
          // 返回权限编码列表
        return permissions.stream()
                .map(SysPermissionEntity::getPermissionCode)
                .collect(Collectors.toList());
      } catch (Exception e) {
          log.error("获取用户权限失败，userId: {}", userId, e);
          // 如果查询失败（如表不存在），返回空列表，避免影响登录流程
          return new ArrayList<>();
      }
   }

   /**
    * 检查用户是否有某个角色
    * @param userId 用户 ID
    * @param roleCode 角色编码
    * @return true-有该角色，false-没有该角色
    */
 public boolean hasRole(String userId, String roleCode) {
      List<String> roles = getUserRoles(userId);
    return roles.contains(roleCode);
   }

   /**
    * 检查用户是否有某个权限
    * @param userId 用户 ID
    * @param permissionCode 权限编码
    * @return true-有该权限，false-没有该权限
    */
 public boolean hasPermission(String userId, String permissionCode) {
      List<String> permissions = getUserPermissions(userId);
     // 如果是 ADMIN 角色，直接返回 true（超级管理员拥有所有权限）
     if (hasRole(userId, "ADMIN")) {
      return true;
     }
    return permissions.contains(permissionCode);
   }

   /**
    * 获取所有权限列表（包含已删除的，用于完整展示）
    */
   public List<SysPermissionEntity> getAllPermissions() {
       log.info("获取所有权限列表");
       LambdaQueryWrapper<SysPermissionEntity> queryWrapper= new LambdaQueryWrapper<>();
       queryWrapper.orderByAsc(SysPermissionEntity::getSortOrder);
       List<SysPermissionEntity> permissions = sysPermissionMapper.selectList(queryWrapper);
       log.info("获取到 {} 个权限", permissions.size());
       return permissions;
   }

   /**
    * 根据 ID 获取权限详情
    */
   public SysPermissionEntity getPermissionById(String id) {
       return sysPermissionMapper.selectById(id);
   }

   /**
    * 新增权限
    */
   @Transactional(rollbackFor = Exception.class)
   public boolean createPermission(SysPermissionEntity permission) {
       // 检查权限编码是否已存在
       LambdaQueryWrapper<SysPermissionEntity> queryWrapper = new LambdaQueryWrapper<>();
       queryWrapper.eq(SysPermissionEntity::getPermissionCode, permission.getPermissionCode());
       Long count = sysPermissionMapper.selectCount(queryWrapper);
       if (count > 0) {
           throw new RuntimeException("权限编码已存在");
       }
       
       int result = sysPermissionMapper.insert(permission);
       return result> 0;
   }

   /**
    * 更新权限
    */
   @Transactional(rollbackFor = Exception.class)
   public boolean updatePermission(SysPermissionEntity permission) {
       // 检查权限编码是否已被其他权限使用
       LambdaQueryWrapper<SysPermissionEntity> queryWrapper= new LambdaQueryWrapper<>();
       queryWrapper.eq(SysPermissionEntity::getPermissionCode, permission.getPermissionCode())
                  .ne(SysPermissionEntity::getId, permission.getId());
       Long count = sysPermissionMapper.selectCount(queryWrapper);
       if (count > 0) {
           throw new RuntimeException("权限编码已存在");
       }
       
       int result = sysPermissionMapper.updateById(permission);
       return result> 0;
   }

   /**
    * 删除权限
    */
   @Transactional(rollbackFor = Exception.class)
   public boolean deletePermission(String id) {
       // 检查是否有角色使用了该权限
       LambdaQueryWrapper<SysRolePermissionRelEntity> relWrapper = new LambdaQueryWrapper<>();
       relWrapper.eq(SysRolePermissionRelEntity::getPermissionId, id);
       Long count = sysRolePermissionRelMapper.selectCount(relWrapper);
       if (count > 0) {
           throw new RuntimeException("该权限已被" + count + "个角色使用，无法删除");
       }
       
       int result = sysPermissionMapper.deleteById(id);
       return result > 0;
   }
}
