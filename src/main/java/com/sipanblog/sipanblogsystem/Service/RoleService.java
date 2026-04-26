package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysPermissionEntity;
import com.sipanblog.sipanblogsystem.Entity.SysRoleEntity;
import com.sipanblog.sipanblogsystem.Entity.SysRolePermissionRelEntity;
import com.sipanblog.sipanblogsystem.Mapper.SysPermissionMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysRoleMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysRolePermissionRelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionRelMapper sysRolePermissionRelMapper;

    /**
     * 获取角色列表（包含已删除的）
     */
    public List<SysRoleEntity> getRoleList() {
        LambdaQueryWrapper<SysRoleEntity> queryWrapper= new LambdaQueryWrapper<>();
        queryWrapper.orderByAsc(SysRoleEntity::getSortOrder);
        return sysRoleMapper.selectList(queryWrapper);
    }

    /**
     * 根据 ID 获取角色详情
     */
    public SysRoleEntity getRoleById(String id) {
        return sysRoleMapper.selectById(id);
    }

    /**
     * 新增角色
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean createRole(SysRoleEntity role) {
        // 检查角色编码是否已存在（排除已删除的记录）
        LambdaQueryWrapper<SysRoleEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRoleEntity::getRoleCode, role.getRoleCode())
                   .eq(SysRoleEntity::getDeleted, 0); // 只检查未删除的记录
        Long count = sysRoleMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new RuntimeException("角色编码已存在");
        }
        
        int result = sysRoleMapper.insert(role);
        return result> 0;
    }

    /**
     * 更新角色
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRole(SysRoleEntity role) {
        // 检查角色编码是否已被其他角色使用（排除已删除的记录和自身）
        LambdaQueryWrapper<SysRoleEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRoleEntity::getRoleCode, role.getRoleCode())
                   .ne(SysRoleEntity::getId, role.getId())
                   .eq(SysRoleEntity::getDeleted, 0); // 只检查未删除的记录
        Long count = sysRoleMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new RuntimeException("角色编码已存在");
        }
        
        int result = sysRoleMapper.updateById(role);
        return result > 0;
    }

    /**
     * 删除角色
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteRole(String id) {
        // 先删除该角色的所有权限关联
        LambdaQueryWrapper<SysRolePermissionRelEntity> relWrapper = new LambdaQueryWrapper<>();
        relWrapper.eq(SysRolePermissionRelEntity::getRoleId, id);
        sysRolePermissionRelMapper.delete(relWrapper);
        
        // 再删除角色
        int result = sysRoleMapper.deleteById(id);
        return result > 0;
    }

    /**
     * 获取所有权限列表
     */
    public List<SysPermissionEntity> getAllPermissions() {
        log.info("获取所有可见权限列表");
        LambdaQueryWrapper<SysPermissionEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysPermissionEntity::getVisible, 1)
                   .orderByAsc(SysPermissionEntity::getSortOrder);
        List<SysPermissionEntity> permissions = sysPermissionMapper.selectList(queryWrapper);
        log.info("获取到 {} 个权限", permissions.size());
        return permissions;
    }

    /**
     * 获取角色的权限 ID 列表
     */
    public List<String> getRolePermissionIds(String roleId) {
        log.info("获取角色 [{}] 的权限 ID 列表", roleId);
        LambdaQueryWrapper<SysRolePermissionRelEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRolePermissionRelEntity::getRoleId, roleId);
        List<SysRolePermissionRelEntity> rels = sysRolePermissionRelMapper.selectList(queryWrapper);
        
        List<String> permissionIds = rels.stream()
                .map(SysRolePermissionRelEntity::getPermissionId)
                .collect(Collectors.toList());
        
        log.info("角色 [{}] 的权限 ID 列表：{}", roleId, permissionIds);
        return permissionIds;
    }

    /**
     * 为角色分配权限
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean assignPermissions(String roleId, List<String> permissionIds) {
        log.info("开始为角色 [{}] 分配权限，权限 ID 列表：{}", roleId, permissionIds);
        
        // 先删除该角色的所有权限
        LambdaQueryWrapper<SysRolePermissionRelEntity> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(SysRolePermissionRelEntity::getRoleId, roleId);
        int deletedCount = sysRolePermissionRelMapper.delete(deleteWrapper);
        log.info("删除了 {} 条旧权限记录", deletedCount);
        
        // 批量插入新权限
        if (permissionIds != null && !permissionIds.isEmpty()) {
            List<SysRolePermissionRelEntity> rels = new ArrayList<>();
            for (String permissionId : permissionIds) {
                SysRolePermissionRelEntity rel = new SysRolePermissionRelEntity();
                rel.setRoleId(roleId);
                rel.setPermissionId(permissionId);
                rels.add(rel);
            }
            
            log.info("准备插入 {} 条新权限记录", rels.size());
            
            // 批量插入
            int batchSize = 100;
            int totalInserted = 0;
            for (int i = 0; i < rels.size(); i += batchSize) {
                int end = Math.min(i + batchSize, rels.size());
                List<SysRolePermissionRelEntity> batch = rels.subList(i, end);
                for (SysRolePermissionRelEntity rel : batch) {
                    sysRolePermissionRelMapper.insert(rel);
                    totalInserted++;
                }
            }
            log.info("成功插入 {} 条权限记录", totalInserted);
        } else {
            log.info("权限 ID 列表为空或 null，未分配权限");
        }
        
        return true;
    }
}
