package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysPermissionEntity;
import com.sipanblog.sipanblogsystem.Service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 权限管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/permission")
@RequiredArgsConstructor
public class PermissionController {

   private final PermissionService permissionService;

    /**
     * 获取所有权限列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<List<SysPermissionEntity>> getAllPermissions() {
        log.info("获取权限列表");
        List<SysPermissionEntity> permissions = permissionService.getAllPermissions();
        log.info("返回权限列表，共 {} 个", permissions.size());
        return ResponseDTO.success(permissions);
    }

    /**
     * 获取权限详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<SysPermissionEntity> getPermissionDetail(@PathVariable String id) {
        SysPermissionEntity permission = permissionService.getPermissionById(id);
        if (permission == null) {
            return ResponseDTO.error("权限不存在");
        }
        return ResponseDTO.success(permission);
    }

    /**
     * 新增权限
     */
    @PostMapping("/add")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> addPermission(@RequestBody SysPermissionEntity permission) {
        try {
            log.info("创建权限：{}", permission.getPermissionCode());
            boolean result = permissionService.createPermission(permission);
            log.info("创建权限成功：{}", permission.getPermissionCode());
            return result ? ResponseDTO.success("添加成功", true) : ResponseDTO.error("添加失败");
        } catch (Exception e) {
            log.error("创建权限失败：{}", permission.getPermissionCode(), e);
            return ResponseDTO.error(e.getMessage());
        }
    }

    /**
     * 更新权限
     */
    @PutMapping("/update")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> updatePermission(@RequestBody SysPermissionEntity permission) {
        try {
            log.info("更新权限：{}", permission.getId());
            boolean result = permissionService.updatePermission(permission);
            log.info("更新权限成功：{}", permission.getId());
            return result ? ResponseDTO.success("更新成功", true) : ResponseDTO.error("更新失败");
        } catch (Exception e) {
            log.error("更新权限失败：{}", permission.getId(), e);
            return ResponseDTO.error(e.getMessage());
        }
    }

    /**
     * 删除权限
     */
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> deletePermission(@PathVariable String id) {
        try {
            log.info("删除权限：{}", id);
            boolean result = permissionService.deletePermission(id);
            log.info("删除权限成功：{}", id);
            return result ? ResponseDTO.success("删除成功", true) : ResponseDTO.error("删除失败");
        } catch (Exception e) {
            log.error("删除权限失败：{}", id, e);
            return ResponseDTO.error(e.getMessage());
        }
    }
}
