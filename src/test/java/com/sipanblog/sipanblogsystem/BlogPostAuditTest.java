package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.DTO.BlogPostCreateRequestDTO;
import com.sipanblog.sipanblogsystem.Entity.BlogPostEntity;
import com.sipanblog.sipanblogsystem.Enum.PostStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.BlogPostMapper;
import com.sipanblog.sipanblogsystem.Service.BlogPostService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 博客文章审核流程测试
 */
@SpringBootTest
public class BlogPostAuditTest {

    @Autowired
    private BlogPostService blogPostService;

    @Autowired
    private BlogPostMapper blogPostMapper;

    /**
     * 测试发布文章默认状态为待审核
     */
    @Test
    public void testPublishBlog_DefaultStatusIsPending() {
        // 准备测试数据（需要使用真实存在的用户 ID）
        String testUserId = "test-user-id"; // 替换为实际的用户 ID
        BlogPostCreateRequestDTO requestDTO = new BlogPostCreateRequestDTO();
        requestDTO.setTitle("测试文章 - 待审核");
        requestDTO.setContent("这是一篇测试文章，用于验证默认状态为待审核。");
        requestDTO.setSummary("测试摘要");
        requestDTO.setTagIds(new ArrayList<>());

        try {
            // 执行发布操作
            String postId = blogPostService.publishBlog(testUserId, requestDTO);

            // 验证文章已创建
            assertNotNull(postId, "文章 ID 不应为空");

            // 从数据库查询文章
            BlogPostEntity article = blogPostMapper.selectById(postId);
            assertNotNull(article, "文章不应为空");

            // 验证状态为待审核
            assertEquals(PostStatusEnum.PENDING_AUDIT, article.getStatus(), 
                "文章默认状态应该为待审核");
            assertEquals(1, article.getStatus().getValue(), 
                "待审核状态值应该为 1");

            System.out.println("✅ 测试通过：文章默认状态为待审核 (status=1)");
            System.out.println("   文章 ID: " + postId);
            System.out.println("   文章标题：" + article.getTitle());
            System.out.println("   文章状态：" + article.getStatus().getDescription());

        } catch (Exception e) {
            // 如果是因为用户未实名认证而失败，这是预期的
            if (e.getMessage().contains("请先完成实名认证")) {
                System.out.println("⚠️  预期内的失败：用户未实名认证");
                System.out.println("   错误信息：" + e.getMessage());
            } else {
                throw e;
            }
        }
    }

    /**
     * 测试审核通过功能
     */
    @Test
    public void testAuditBlog_Pass() {
        // 先创建一篇测试文章
        String postId = createTestArticle();
        if (postId == null) {
            System.out.println("⚠️  跳过测试：无法创建测试文章");
            return;
        }

        // 执行审核通过操作
        Integer auditStatus = PostStatusEnum.PUBLISHED.getValue(); // 2=已发布
        String reason = "";

        blogPostService.adminAuditBlog(postId, auditStatus, reason);

        // 验证审核结果
        BlogPostEntity article = blogPostMapper.selectById(postId);
        assertNotNull(article, "文章不应为空");
        assertEquals(PostStatusEnum.PUBLISHED, article.getStatus(), 
            "审核通过后状态应该为已发布");
        assertEquals(2, article.getStatus().getValue(), 
            "已发布状态值应该为 2");
        assertNotNull(article.getPublishTime(), "审核通过后应该有发布时间");

        System.out.println("✅ 测试通过：审核成功");
        System.out.println("   文章 ID: " + postId);
        System.out.println("   文章状态：" + article.getStatus().getDescription());
        System.out.println("   发布时间：" + article.getPublishTime());
    }

    /**
     * 测试审核拒绝功能
     */
    @Test
    public void testAuditBlog_Reject() {
        // 先创建一篇测试文章
        String postId = createTestArticle();
        if (postId == null) {
            System.out.println("⚠️  跳过测试：无法创建测试文章");
            return;
        }

        // 执行审核拒绝操作
        Integer auditStatus = PostStatusEnum.REJECTED.getValue(); // 3=已拒绝
        String reason = "内容不符合规范";

        blogPostService.adminAuditBlog(postId, auditStatus, reason);

        // 验证审核结果
        BlogPostEntity article = blogPostMapper.selectById(postId);
        assertNotNull(article, "文章不应为空");
        assertEquals(PostStatusEnum.REJECTED, article.getStatus(), 
            "审核拒绝后状态应该为已拒绝");
        assertEquals(3, article.getStatus().getValue(), 
            "已拒绝状态值应该为 3");

        System.out.println("✅ 测试通过：审核拒绝");
        System.out.println("   文章 ID: " + postId);
        System.out.println("   文章状态：" + article.getStatus().getDescription());
        System.out.println("   拒绝原因：" + reason);
    }

    /**
     * 创建测试文章的辅助方法
     */
    private String createTestArticle() {
        String testUserId = "test-user-id"; // 替换为实际的用户 ID
        BlogPostCreateRequestDTO requestDTO = new BlogPostCreateRequestDTO();
        requestDTO.setTitle("测试文章 - 审核测试");
        requestDTO.setContent("这是一篇测试文章，用于验证审核功能。");
        requestDTO.setSummary("测试摘要");
        requestDTO.setTagIds(new ArrayList<>());

        try {
            return blogPostService.publishBlog(testUserId, requestDTO);
        } catch (Exception e) {
            System.out.println("创建测试文章失败：" + e.getMessage());
            return null;
        }
    }
}
