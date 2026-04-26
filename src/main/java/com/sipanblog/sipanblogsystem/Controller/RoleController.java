package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysPermissionEntity;
import com.sipanblog.sipanblogsystem.Entity.SysRoleEntity;
import com.sipanblog.sipanblogsystem.Service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 角色管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/role")
@RequiredArgsConstructor
public class RoleController {

   private final RoleService roleService;

    /**
     * 获取角色列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<List<SysRoleEntity>> getRoleList() {
        log.info("获取角色列表");
        List<SysRoleEntity> roles = roleService.getRoleList();
        log.info("返回角色列表，共 {} 个", roles.size());
        return ResponseDTO.success(roles);
    }

    /**
     * 获取角色详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<SysRoleEntity> getRoleDetail(@PathVariable String id) {
        SysRoleEntity role = roleService.getRoleById(id);
        if (role == null) {
            return ResponseDTO.error("角色不存在");
        }
        return ResponseDTO.success(role);
    }

    /**
     * 新增角色
     */
    @PostMapping("/add")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> addRole(@RequestBody SysRoleEntity role) {
        try {
            log.info("创建角色：{}", role.getRoleCode());
            boolean result = roleService.createRole(role);
            log.info("创建角色成功：{}", role.getRoleCode());
            return result ? ResponseDTO.success("添加成功", true) : ResponseDTO.error("添加失败");
        } catch (Exception e) {
            log.error("创建角色失败：{}", role.getRoleCode(), e);
            return ResponseDTO.error(e.getMessage());
        }
    }

    /**
     * 更新角色
     */
    @PutMapping("/update")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> updateRole(@RequestBody SysRoleEntity role) {
        try {
            log.info("更新角色：{}", role.getId());
            boolean result = roleService.updateRole(role);
            log.info("更新角色成功：{}", role.getId());
            return result ? ResponseDTO.success("更新成功", true) : ResponseDTO.error("更新失败");
        } catch (Exception e) {
            log.error("更新角色失败：{}", role.getId(), e);
            return ResponseDTO.error(e.getMessage());
        }
    }

    /**
     * 删除角色
     */
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> deleteRole(@PathVariable String id) {
        try {
            log.info("删除角色：{}", id);
            boolean result = roleService.deleteRole(id);
            log.info("删除角色成功：{}", id);
            return result ? ResponseDTO.success("删除成功", true) : ResponseDTO.error("删除失败");
        } catch (Exception e) {
            log.error("删除角色失败：{}", id, e);
            return ResponseDTO.error(e.getMessage());
        }
    }

    /**
     * 获取所有权限列表（包含已删除的）
     */
    @GetMapping("/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<List<SysPermissionEntity>> getAllPermissions() {
        log.info("获取所有权限列表");
        List<SysPermissionEntity> permissions = roleService.getAllPermissions();
        log.info("返回权限列表，共 {} 个", permissions.size());
        return ResponseDTO.success(permissions);
    }

    /**
     * 获取角色的权限 ID 列表
     */
    @GetMapping("/{roleId}/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<List<String>> getRolePermissions(@PathVariable String roleId) {
        log.info("获取角色 [{}] 的权限", roleId);
        List<String> permissionIds = roleService.getRolePermissionIds(roleId);
        log.info("角色 [{}] 的权限数量：{}", roleId, permissionIds.size());
        return ResponseDTO.success(permissionIds);
    }

    /**
     * 为角色分配权限
     */
    @PostMapping("/{roleId}/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> assignPermissions(
            @PathVariable String roleId,
            @RequestBody Map<String, Object> params) {
        try {
            log.info("为角色 [{}] 分配权限", roleId);
            @SuppressWarnings("unchecked")
            List<String> permissionIds = (List<String>) params.get("permissionIds");
            boolean result = roleService.assignPermissions(roleId, permissionIds);
            log.info("为角色 [{}] 分配权限成功", roleId);
            return result ? ResponseDTO.success("分配成功", true) : ResponseDTO.error("分配失败");
        } catch (Exception e) {
            log.error("为角色 [{}] 分配权限失败", roleId, e);
            return ResponseDTO.error(e.getMessage());
        }
    }
}
