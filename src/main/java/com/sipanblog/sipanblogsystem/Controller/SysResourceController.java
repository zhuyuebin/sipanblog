package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysResourceEntity;
import com.sipanblog.sipanblogsystem.Enum.BizTypeEnum;
import com.sipanblog.sipanblogsystem.Service.SysResourceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统资源文件控制器
 */
@RestController
@RequestMapping("/api/resource")
@RequiredArgsConstructor
public class SysResourceController {

    private final SysResourceService sysResourceService;

    /**
     * 查询当前用户的博文图片资源列表
     */
    @PreAuthorize("hasAuthority('ROLE_USER') or hasAuthority('ROLE_ADMIN')")
    @GetMapping("/list/post-images")
    public ResponseDTO<List<SysResourceEntity>> listPostImages(Authentication authentication) {
        String userId = ((org.springframework.security.core.userdetails.User) authentication.getPrincipal()).getUsername();
        
        // 查询用户的博文图片资源
        List<SysResourceEntity> resources = sysResourceService.listByUserIdAndType(
            userId, 
            BizTypeEnum.BLOG_POST_IMAGE.getValue()
        );
        
        return ResponseDTO.success(resources);
    }
    
    /**
     * 查询当前用户的所有文件资源列表（包括图片和附件）
     */
    @PreAuthorize("hasAuthority('ROLE_USER') or hasAuthority('ROLE_ADMIN')")
    @GetMapping("/list/my-files")
    public ResponseDTO<List<SysResourceEntity>> listMyFiles(Authentication authentication) {
        String userId = ((org.springframework.security.core.userdetails.User) authentication.getPrincipal()).getUsername();
        
        // 查询用户的所有资源（包括 BLOG_POST_IMAGE 和 BLOG_POST_FILE）
        List<SysResourceEntity> imageResources = sysResourceService.listByUserIdAndType(
            userId, 
            BizTypeEnum.BLOG_POST_IMAGE.getValue()
        );
        
        List<SysResourceEntity> fileResources = sysResourceService.listByUserIdAndType(
            userId,
            BizTypeEnum.BLOG_POST_FILE.getValue()
        );
        
        // 合并两个列表
        List<SysResourceEntity> allResources = new java.util.ArrayList<>();
        allResources.addAll(imageResources);
        allResources.addAll(fileResources);
        
        // 按创建时间倒序排列
        allResources.sort((a, b) -> b.getCreateTime().compareTo(a.getCreateTime()));
        
        return ResponseDTO.success(allResources);
    }

    /**
     * 删除资源文件（软删除）
     */
    @PreAuthorize("hasAuthority('ROLE_USER') or hasAuthority('ROLE_ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseDTO<String> deleteResource(@PathVariable String id) {
        sysResourceService.deleteResource(id);
        return ResponseDTO.success("删除成功");
    }
}
