package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentReportEntity;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Enum.CommentStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentReportMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Service.BlogCommentReportService;
import com.sipanblog.sipanblogsystem.Service.BlogCommentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 评论举报功能测试
 */
@SpringBootTest
public class CommentReportTest {

    @Autowired
    private BlogCommentReportService blogCommentReportService;

    @Autowired
    private BlogCommentService blogCommentService;

    @Autowired
    private BlogCommentMapper blogCommentMapper;

    @Autowired
    private BlogCommentReportMapper blogCommentReportMapper;

    @Autowired
    private SysAuthIndexMapper sysAuthIndexMapper;

    /**
     * 测试举报评论功能
     */
    @Test
    public void testReportComment() {
        // 1. 创建一条测试评论
        BlogCommentEntity comment = createTestComment();
        assertNotNull(comment, "创建评论失败");
        
        String commentId = comment.getId();
        System.out.println("✅ 测试评论创建成功，ID: " + commentId);
        
        // 2. 第一次举报（应该成功）
        try {
            blogCommentReportService.reportComment(commentId, "测试举报原因 1");
            System.out.println("✅ 第一次举报成功");
        } catch (Exception e) {
            fail("第一次举报失败：" + e.getMessage());
        }
        
        // 3. 第二次举报（同一个用户重复举报，应该失败）
        try {
            blogCommentReportService.reportComment(commentId, "测试举报原因 2");
            fail("重复举报应该失败");
        } catch (Exception e) {
            System.out.println("✅ 重复举报被正确拦截：" + e.getMessage());
        }
        
        // 4. 验证举报记录已创建
        List<BlogCommentReportEntity> reports = blogCommentReportMapper.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BlogCommentReportEntity>()
                .eq(BlogCommentReportEntity::getCommentId, commentId)
        );
        assertEquals(1, reports.size(), "应该只有 1 条举报记录");
        System.out.println("✅ 举报记录创建成功，共 " + reports.size() + " 条");
    }

    /**
     * 测试审核举报功能
     */
    @Test
    public void testAuditReport() {
        // 1. 创建测试评论和举报
        BlogCommentEntity comment = createTestComment();
        String commentId = comment.getId();
        blogCommentReportService.reportComment(commentId, "测试举报原因");
        
        // 2. 获取举报记录
        List<BlogCommentReportEntity> reports = blogCommentReportMapper.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BlogCommentReportEntity>()
                .eq(BlogCommentReportEntity::getCommentId, commentId)
        );
        assertEquals(1, reports.size(), "应该有 1 条举报记录");
        
        String reportId = reports.get(0).getId();
        System.out.println("✅ 举报记录 ID: " + reportId);
        
        // 3. 测试审核通过（举报成立）
        String auditorId = getAdminUserId();
        blogCommentReportService.auditReport(reportId, 1, "测试审核通过", auditorId);
        
        // 4. 验证举报状态已更新
        BlogCommentReportEntity updatedReport = blogCommentReportMapper.selectById(reportId);
        assertNotNull(updatedReport, "举报记录不应为空");
        assertEquals(1, updatedReport.getStatus().getValue(), "举报状态应该为已处理");
        assertEquals(1, updatedReport.getAuditResult().getValue(), "审核结果应该为举报成立");
        System.out.println("✅ 举报审核成功，状态：" + updatedReport.getStatus().getDescription() + 
                          ", 结果：" + updatedReport.getAuditResult().getDescription());
        
        // 5. 验证评论状态已被隐藏
        BlogCommentEntity updatedComment = blogCommentMapper.selectById(commentId);
        assertEquals(CommentStatusEnum.HIDDEN, updatedComment.getStatus(), "评论应该被隐藏");
        System.out.println("✅ 评论已被隐藏，状态：" + updatedComment.getStatus().getDescription());
    }

    /**
     * 测试批量审核举报
     */
    @Test
    public void testBatchAuditReports() {
        // 1. 创建多条测试举报
        String[] reportIds = new String[3];
        for (int i = 0; i < 3; i++) {
            BlogCommentEntity comment = createTestComment();
            blogCommentReportService.reportComment(comment.getId(), "批量测试举报" + i);
            
            List<BlogCommentReportEntity> reports = blogCommentReportMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BlogCommentReportEntity>()
                    .eq(BlogCommentReportEntity::getCommentId, comment.getId())
            );
            reportIds[i] = reports.get(0).getId();
        }
        
        System.out.println("✅ 创建了 3 条测试举报");
        
        // 2. 批量审核（全部通过）
        String auditorId = getAdminUserId();
        blogCommentReportService.batchAuditReports(
            java.util.Arrays.asList(reportIds), 
            1, // 举报成立
            auditorId
        );
        
        // 3. 验证所有举报都已处理
        for (String reportId : reportIds) {
            BlogCommentReportEntity report = blogCommentReportMapper.selectById(reportId);
            assertEquals(1, report.getStatus().getValue(), "举报状态应该为已处理");
            assertEquals(1, report.getAuditResult().getValue(), "审核结果应该为举报成立");
        }
        
        System.out.println("✅ 批量审核成功，共处理 " + reportIds.length + " 条举报");
    }

    /**
     * 测试待审核举报数量统计
     */
    @Test
    public void testGetPendingReportCount() {
        // 1. 创建测试举报
        for (int i = 0; i < 5; i++) {
            BlogCommentEntity comment = createTestComment();
            blogCommentReportService.reportComment(comment.getId(), "测试举报" + i);
        }
        
        // 2. 获取待审核数量
        Long pendingCount = blogCommentReportService.getPendingReportCount();
        assertTrue(pendingCount > 0, "待审核举报数量应该大于 0");
        
        System.out.println("✅ 当前待审核举报数量：" + pendingCount);
    }

    /**
     * 测试删除评论功能（级联删除）
     */
    @Test
    public void testDeleteCommentWithReplies() {
        // 1. 创建一条父评论
        BlogCommentEntity parentComment = createTestComment();
        assertNotNull(parentComment, "创建父评论失败");
        String parentCommentId = parentComment.getId();
        System.out.println("✅ 父评论创建成功，ID: " + parentCommentId);
        
        // 2. 创建多条子评论（回复）
        String[] childCommentIds = new String[3];
        for (int i = 0; i < 3; i++) {
            BlogCommentEntity childComment = new BlogCommentEntity();
            childComment.setId(java.util.UUID.randomUUID().toString().replace("-", ""));
            childComment.setCommentNo("CHILD_" + System.currentTimeMillis() + "_" + i);
            childComment.setPostId("test-post-id");
            childComment.setParentId(parentCommentId);
            childComment.setUserId(getTestUserId());
            childComment.setContent("子评论" + i);
            childComment.setStatus(CommentStatusEnum.SHOW);
            childComment.setLikeCount(0L);
            childComment.setDeleted(0);
            
            blogCommentMapper.insert(childComment);
            childCommentIds[i] = childComment.getId();
        }
        System.out.println("✅ 创建了 3 条子评论");
        
        // 3. 验证子评论存在
        for (String childId : childCommentIds) {
            BlogCommentEntity child = blogCommentMapper.selectById(childId);
            assertNotNull(child, "子评论应该存在");
            assertEquals(0, child.getDeleted(), "子评论应该是未删除状态");
        }
        
        // 4. 删除父评论（应该级联删除所有子评论）
        try {
            blogCommentService.deleteComment(parentCommentId);
            System.out.println("✅ 删除父评论成功");
        } catch (Exception e) {
            fail("删除父评论失败：" + e.getMessage());
        }
        
        // 5. 验证父评论已被删除
        BlogCommentEntity deletedParent = blogCommentMapper.selectById(parentCommentId);
        assertNotNull(deletedParent, "父评论实体不应为 null");
        assertEquals(1, deletedParent.getDeleted(), "父评论应该是已删除状态");
        System.out.println("✅ 父评论已被删除");
        
        // 6. 验证所有子评论也被删除
        for (String childId : childCommentIds) {
            BlogCommentEntity deletedChild = blogCommentMapper.selectById(childId);
            assertNotNull(deletedChild, "子评论实体不应为 null");
            assertEquals(1, deletedChild.getDeleted(), "子评论应该是已删除状态");
        }
        System.out.println("✅ 所有子评论都已被级联删除");
    }

    /**
     * 创建测试评论
     */
    private BlogCommentEntity createTestComment() {
        BlogCommentEntity comment = new BlogCommentEntity();
        comment.setId(java.util.UUID.randomUUID().toString().replace("-", ""));
        comment.setCommentNo("TEST_" + System.currentTimeMillis());
        comment.setPostId("test-post-id");
        comment.setUserId(getTestUserId());
        comment.setContent("测试评论内容");
        comment.setStatus(CommentStatusEnum.SHOW);
        comment.setLikeCount(0L);
        comment.setDeleted(0);
        
        blogCommentMapper.insert(comment);
        return comment;
    }

    /**
     * 获取测试用户 ID
     */
    private String getTestUserId() {
        // 尝试获取一个真实存在的用户 ID
        SysAuthIndexEntity user = sysAuthIndexMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysAuthIndexEntity>()
                .last("LIMIT 1")
        );
        
        if (user != null) {
            return user.getId();
        }
        
        // 如果没有用户，返回一个测试 ID
        return "test-user-" + System.currentTimeMillis();
    }

    /**
     * 获取管理员用户 ID
     */
    private String getAdminUserId() {
        // 尝试获取管理员用户
        SysAuthIndexEntity admin = sysAuthIndexMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysAuthIndexEntity>()
                .eq(SysAuthIndexEntity::getUserType, 3) // 管理员类型
                .last("LIMIT 1")
        );
        
        if (admin != null) {
            return admin.getId();
        }
        
        // 如果没有管理员，返回测试 ID
        return "admin-" + System.currentTimeMillis();
    }
}
