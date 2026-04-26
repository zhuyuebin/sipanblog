package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentReportEntity;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Service.BlogCommentReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 博客评论举报控制器
 */
@RestController
@RequestMapping("/api/admin/comment-report")
@RequiredArgsConstructor
public class BlogCommentReportController {

    private final BlogCommentReportService blogCommentReportService;

    /**
     * 分页查询举报列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Map<String, Object>> listReports(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer auditResult) {
        
        Map<String, Object> result = blogCommentReportService.listReportsWithDetails(pageNum, pageSize, status, auditResult);
        return ResponseDTO.success(result);
    }

    /**
     * 获取待审核举报数量
     */
    @GetMapping("/pending-count")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Long> getPendingReportCount() {
        Long count = blogCommentReportService.getPendingReportCount();
        return ResponseDTO.success(count);
    }

    /**
     * 审核举报
     */
    @PostMapping("/audit/{reportId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Void> auditReport(
            @PathVariable String reportId,
            @RequestBody Map<String, Object> params,
            Authentication authentication) {
        
        Integer auditResult = (Integer) params.get("auditResult");
        String remark = (String) params.get("remark");
        
        // 获取审核人 ID
        String auditorId = null;
        if (authentication != null && authentication.isAuthenticated()) {
            User principal = (User) authentication.getPrincipal();
            auditorId = principal.getPassword();
        }
        
        blogCommentReportService.auditReport(reportId, auditResult, remark, auditorId);
        return ResponseDTO.success("审核成功", null);
    }

    /**
     * 批量审核举报
     */
    @PostMapping("/batch-audit")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Void> batchAuditReports(
            @RequestBody Map<String, Object> params,
            Authentication authentication) {
        
        List<String> ids = (List<String>) params.get("ids");
        Integer auditResult = (Integer) params.get("auditResult");
        
        // 获取审核人 ID
        String auditorId = null;
        if (authentication != null && authentication.isAuthenticated()) {
            User principal = (User) authentication.getPrincipal();
            auditorId = principal.getPassword();
        }
        
        blogCommentReportService.batchAuditReports(ids, auditResult, auditorId);
        return ResponseDTO.success("批量审核成功", null);
    }
}
