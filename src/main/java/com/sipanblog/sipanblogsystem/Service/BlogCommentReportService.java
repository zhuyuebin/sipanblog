package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentReportEntity;

import java.util.Map;

/**
 * 博客评论举报服务接口
 */
public interface BlogCommentReportService {

    /**
     * 分页查询举报列表
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param status 举报状态
     * @param auditResult 审核结果
     * @return 分页结果
     */
    Page<BlogCommentReportEntity> listReports(Integer pageNum, Integer pageSize, Integer status, Integer auditResult);

    /**
     * 分页查询举报列表 (包含详细信息)
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param status 举报状态
     * @param auditResult 审核结果
     * @return 包含举报列表、总数等信息的 Map
     */
    Map<String, Object> listReportsWithDetails(Integer pageNum, Integer pageSize, Integer status, Integer auditResult);

    /**
     * 举报评论
     * @param commentId 评论 ID
     * @param reason 举报原因
     */
    void reportComment(String commentId, String reason);

    /**
     * 审核举报
     * @param reportId 举报 ID
     * @param auditResult 审核结果：1-举报成立，2-举报不成立
     * @param remark 审核备注
     * @param auditorId 审核人 ID
     */
    void auditReport(String reportId, Integer auditResult, String remark, String auditorId);

    /**
     * 批量审核举报
     * @param reportIds 举报 ID 列表
     * @param auditResult 审核结果
     * @param auditorId 审核人 ID
     */
    void batchAuditReports(java.util.List<String> reportIds, Integer auditResult, String auditorId);

    /**
     * 获取待审核的举报数量
     * @return 待审核数量
     */
    Long getPendingReportCount();
}
