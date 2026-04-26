package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.*;
import com.sipanblog.sipanblogsystem.Service.BlogPostService;
import com.sipanblog.sipanblogsystem.Utils.IpUtil;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;

/**
 * 博客文章 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/blog")
@RequiredArgsConstructor
public class BlogPostController {

    private final BlogPostService blogPostService;
    private final JwtUtil jwtUtil;

    /**
     * 发布博客文章
     */
    @PostMapping("/post")
  public ResponseDTO<String> createBlog(@RequestHeader("Authorization") String token,
                                          @Valid @RequestBody BlogPostCreateRequestDTO requestDTO) {
        // 从 Token 中解析用户 ID
       String userId = getUserIdFromToken(token);
        
       String postId = blogPostService.publishBlog(userId, requestDTO);
     return ResponseDTO.success("发布成功", postId);
    }

    /**
     * 更新博客文章
     */
    @PutMapping("/post/{postId}")
   public ResponseDTO<Void> updateBlog(@RequestHeader("Authorization") String token,
                                        @PathVariable String postId,
                                        @Valid @RequestBody BlogPostUpdateRequestDTO requestDTO) {
        // 确保路径中的 postId 和请求体中的一致
        requestDTO.setPostId(postId);
        
        String userId = getUserIdFromToken(token);
        blogPostService.updateBlog(userId, requestDTO);
        return ResponseDTO.success("更新成功", null);
    }

    /**
     * 删除博客文章
     */
    @DeleteMapping("/post/{postId}")
   public ResponseDTO<Void> deleteBlog(@RequestHeader("Authorization") String token,
                                        @PathVariable String postId) {
        String userId = getUserIdFromToken(token);
        blogPostService.deleteBlog(userId, postId);
        return ResponseDTO.success("删除成功", null);
    }

    /**
     * 获取博客文章详情
     */
    @GetMapping("/post/{postId}")
   public ResponseDTO<BlogPostResponseDTO> getBlog(@PathVariable String postId, HttpServletRequest request) {
        // 获取访问者信息
        String userId = null;
        String token = request.getHeader("Authorization");
        if (token != null && !token.isEmpty()) {
            try {
                userId = getUserIdFromToken(token);
            } catch (Exception e) {
                // Token 无效或过期，视为匿名访问
                log.debug("无效的 Token，视为匿名访问");
            }
        }
        
        String ipAddress = IpUtil.getClientIp(request);
        
        // 增加浏览次数并记录访问日志
        blogPostService.incrementViewCount(postId, userId, ipAddress);
        
        BlogPostResponseDTO blogPost = blogPostService.getBlogById(postId);
        return ResponseDTO.success(blogPost);
    }

    /**
     * 分页查询博客文章列表
     */
    @GetMapping("/posts")
   public ResponseDTO<Page<BlogPostResponseDTO>> listBlogs(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String titleKeyword,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String tagId,
            @RequestParam(required = false, defaultValue = "create_time") String orderBy,
            @RequestParam(required = false, defaultValue = "desc") String order) {
        
        // 【增强】支持 "hot" 排序，用于综合热度
        if (!Arrays.asList("create_time", "update_time", "publish_time", "view_count", "like_count", "comment_count", "hot").contains(orderBy)) {
            orderBy = "create_time";
        }
        
        BlogPostQueryDTO queryDTO = new BlogPostQueryDTO();
        queryDTO.setPageNum(pageNum);
        queryDTO.setPageSize(pageSize);
        queryDTO.setTitleKeyword(titleKeyword);
        queryDTO.setUserId(userId);
        queryDTO.setStatus(status);
        queryDTO.setTagId(tagId);
        queryDTO.setOrderBy(orderBy);
        queryDTO.setOrder(order);
        
        Page<BlogPostResponseDTO> result = blogPostService.listBlogs(queryDTO);
        return ResponseDTO.success(result);
    }

    /**
     * 查询用户的已发布博客列表
     */
    @GetMapping("/user/{userId}/posts")
   public ResponseDTO<Page<BlogPostResponseDTO>> listUserBlogs(
            @PathVariable String userId,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize) {
        
        Page<BlogPostResponseDTO> result = blogPostService.listUserPublishedBlogs(userId, pageNum, pageSize);
        return ResponseDTO.success(result);
    }

    /**
     * 管理员审核文章
     */
    @PostMapping("/post/audit/{postId}")
   public ResponseDTO<Void> auditBlog(
            @PathVariable String postId,
            @RequestBody Map<String, Object> params) {
        
        Integer auditStatus = (Integer) params.get("auditStatus");
        String reason = (String) params.get("reason");
        
        blogPostService.adminAuditBlog(postId, auditStatus, reason);
        return ResponseDTO.success("审核成功", null);
    }

    /**
     * 批量审核文章
     */
    @PostMapping("/post/batch-audit")
    @PreAuthorize("hasRole('ADMIN')")
   public ResponseDTO<Map<String, Object>> batchAuditBlogs(
            @RequestBody Map<String, Object> params) {
        
        java.util.List<String> ids = (java.util.List<String>) params.get("ids");
        Integer auditStatus = (Integer) params.get("auditStatus");
        String reason = (String) params.get("reason");
        
        if (ids == null || ids.isEmpty()) {
            return ResponseDTO.error("请选择要审核的文章");
        }
        
        if (auditStatus == null) {
            return ResponseDTO.error("审核状态不能为空");
        }
        
        if (auditStatus == 3 && (reason == null || reason.trim().isEmpty())) {
            return ResponseDTO.error("拒绝时必须填写拒绝原因");
        }
        
        Map<String, Object> result = blogPostService.batchAuditBlogs(ids, auditStatus, reason);
        return ResponseDTO.success("批量审核完成", result);
    }

    /**
     * 从 Token 中获取用户 ID
     */
   private String getUserIdFromToken(String token) {
        // 去掉 Bearer 前缀
        if (token.startsWith("Bearer")) {
            token = token.substring(7);
        }
        
        // 使用 JwtUtil 解析 Token 获取用户 ID
     return jwtUtil.getUserIdFromToken(token);
    }
}
