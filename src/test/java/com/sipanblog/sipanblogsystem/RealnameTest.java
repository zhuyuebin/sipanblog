package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.DTO.BlogPostCreateRequestDTO;
import com.sipanblog.sipanblogsystem.Service.BlogPostService;
import com.sipanblog.sipanblogsystem.Service.RealnameService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

/**
 * 实名认证功能测试
 */
@SpringBootTest
public class RealnameTest {

    @Autowired
    private RealnameService realnameService;

    @Autowired
    private BlogPostService blogPostService;

    /**
     * 测试实名认证检查逻辑
     */
    @Test
    public void testRealnameCheck() {
        // 测试用户 ID(需要替换为实际的用户 ID)
        String testUserId = "test-user-id";

        try {
            // 创建请求 DTO
            BlogPostCreateRequestDTO requestDTO = new BlogPostCreateRequestDTO();
            requestDTO.setTitle("测试文章");
            requestDTO.setContent("测试内容");
            requestDTO.setSummary("摘要");
            List<String> tagIds = new ArrayList<>();
            requestDTO.setTagIds(tagIds);
            
            // 尝试发布博客 (应该会抛出异常，因为用户未实名)
            blogPostService.publishBlog(testUserId, requestDTO);
            System.out.println("发布成功");
        } catch (Exception e) {
            System.out.println("发布失败：" + e.getMessage());
        }
    }
}
