package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;
import com.sipanblog.sipanblogsystem.Service.BlogCommentService;
import com.sipanblog.sipanblogsystem.Service.BlogCommentReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 博客评论 Controller
 */
@RestController
@RequestMapping("/api/blog/comment")
@RequiredArgsConstructor
public class BlogCommentController {

    private final BlogCommentService blogCommentService;
    private final BlogCommentReportService blogCommentReportService;

    /**
     * 分页查询评论列表（用于前端博客页面，返回树形结构）
     */
    @GetMapping("/list")
    public ResponseDTO<Map<String, Object>> listComments(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String postId,
            @RequestParam(required = false) String parentId) {
        
        Map<String, Object> result = blogCommentService.listCommentsWithUserInfo(pageNum, pageSize, content, status, postId, parentId);
        return ResponseDTO.success(result);
    }

    /**
     * 分页查询评论列表（用于后端管理页面，返回平铺结构）
     */
    @GetMapping("/admin/list")
    public ResponseDTO<Map<String, Object>> listCommentsForAdmin(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String postId) {
        
        Map<String, Object> result = blogCommentService.listAllCommentsFlat(pageNum, pageSize, content, status, postId);
        return ResponseDTO.success(result);
    }

    /**
     * 管理员审核评论
     */
    @PostMapping("/admin-audit/{commentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Void> adminAuditComment(
            @PathVariable String commentId,
            @RequestBody Map<String, Object> params) {
        
        Integer auditStatus = (Integer) params.get("auditStatus");
        String reason = (String) params.get("reason");
        
        blogCommentService.adminAuditComment(commentId, auditStatus, reason);
        return ResponseDTO.success("审核成功", null);
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/delete/{commentId}")
    public ResponseDTO<Void> deleteComment(@PathVariable String commentId) {
        blogCommentService.deleteComment(commentId);
        return ResponseDTO.success("删除成功", null);
    }

    /**
     * 举报评论
     * 注意：此接口已废弃，请使用 /api/admin/comment-report/report/{commentId}
     */
    @Deprecated
    @PostMapping("/report/{commentId}")
    public ResponseDTO<Void> reportComment(
            @PathVariable String commentId,
            @RequestBody Map<String, String> params) {
        
        String reason = params.get("reason");
        // 委托给新的举报服务处理
        blogCommentReportService.reportComment(commentId, reason);
        return ResponseDTO.success("举报成功", null);
    }

    /**
     * 回复评论
     */
    @PostMapping("/reply")
    public ResponseDTO<Void> replyComment(
            @RequestParam String parentId,
            @RequestParam String content) {
        
        blogCommentService.replyComment(parentId, content);
        return ResponseDTO.success("回复成功", null);
    }

    /**
     * 发表评论
     */
    @PostMapping
    public ResponseDTO<Void> createComment(
            @RequestParam String postId,
            @RequestParam @Valid String content,
            @RequestParam(required = false) String parentId,
            @RequestParam(required = false) String replyUserId) {
        
        blogCommentService.createComment(postId, content, parentId, replyUserId);
        return ResponseDTO.success("评论成功", null);
    }
}
