package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;

import java.util.Map;

/**
 * 博客评论服务接口
 */
public interface BlogCommentService {

    /**
     * 分页查询评论列表
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param content 评论内容关键词
     * @param status 审核状态
     * @param postId 文章 ID
     * @param parentId 父评论 ID（用于查询子评论）
     * @return 分页结果
     */
    Page<BlogCommentEntity> listComments(Integer pageNum, Integer pageSize, String content, Integer status, String postId, String parentId);

    /**
     * 分页查询评论列表（包含用户信息和文章信息）
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param content 评论内容关键词
     * @param status 审核状态
     * @param postId 文章 ID
     * @param parentId 父评论 ID（用于查询子评论）
     * @return 包含评论列表、总数等信息的 Map
     */
    Map<String, Object> listCommentsWithUserInfo(Integer pageNum, Integer pageSize, String content, Integer status, String postId, String parentId);

    /**
     * 查询所有评论（平铺结构，用于后端管理页面）
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param content 评论内容关键词
     * @param status 审核状态（null 表示不过滤）
     * @param postId 文章 ID
     * @return 包含评论列表和分页信息的 Map
     */
    Map<String, Object> listAllCommentsFlat(Integer pageNum, Integer pageSize, String content, Integer status, String postId);

    /**
     * 管理员审核评论
     * @param commentId 评论 ID
     * @param auditStatus 审核状态 0-待审核，1-通过，2-拒绝
     * @param reason 审核原因
     */
    void adminAuditComment(String commentId, Integer auditStatus, String reason);

    /**
     * 删除评论
     * @param commentId 评论 ID
     */
    void deleteComment(String commentId);

    /**
     * 举报评论
     * @param commentId 评论 ID
     * @param reason 举报原因
     */
    void reportComment(String commentId, String reason);

    /**
     * 回复评论
     * @param parentId 父评论 ID
     * @param content 回复内容
     */
    void replyComment(String parentId, String content);

    /**
     * 发表评论
     * @param postId 文章 ID
     * @param content 评论内容
     * @param parentId 父评论 ID（可选）
     * @param replyUserId 回复的用户 ID（可选）
     */
    void createComment(String postId, String content, String parentId, String replyUserId);
}
