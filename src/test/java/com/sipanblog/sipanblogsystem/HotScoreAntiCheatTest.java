package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Entity.BlogPostEntity;
import com.sipanblog.sipanblogsystem.Service.BlogPostService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 热度计算防刷算法测试
 */
@SpringBootTest
public class HotScoreAntiCheatTest {

    @Autowired
    private BlogPostService blogPostService;

    /**
     * 测试对数压缩效果 - 防止单一指标过高
     */
    @Test
    public void testLogCompression() {
        // 创建测试文章
        BlogPostEntity normalPost = createTestPost(100, 50, 30);  // 正常数据
        BlogPostEntity cheatedPost = createTestPost(10000, 50, 30); // 刷了阅读数
        
        double normalScore = getHotScore(normalPost);
        double cheatedScore = getHotScore(cheatedPost);
        
        // 虽然 cheatedPost 的阅读数是 normalPost 的 100 倍
        // 但由于对数压缩，分数不会增长 100 倍
        System.out.println("正常文章分数：" + normalScore);
        System.out.println("刷量文章分数：" + cheatedScore);
        System.out.println("分数倍数：" + (cheatedScore / normalScore));
        
        // 验证：分数增长应该远小于 100 倍（应该在 2-5 倍左右）
        assertTrue(cheatedScore > normalScore, "刷量文章分数应该更高");
        assertTrue(cheatedScore / normalScore < 10, "分数增长应远小于数据增长倍数");
    }

    /**
     * 测试时间衰减效果
     */
    @Test
    public void testTimeDecay() {
        // 新文章（1 天前）
        BlogPostEntity newPost = createTestPostWithTime(100, 50, 30, LocalDateTime.now().minusDays(1));
        // 老文章（60 天前）
        BlogPostEntity oldPost = createTestPostWithTime(100, 50, 30, LocalDateTime.now().minusDays(60));
        
        double newScore = getHotScore(newPost);
        double oldScore = getHotScore(oldPost);
        
        System.out.println("新文章分数（1 天）: " + newScore);
        System.out.println("老文章分数（60 天）: " + oldScore);
        System.out.println("新旧比例：" + (newScore / oldScore));
        
        // 验证：新文章分数应该高于老文章
        assertTrue(newScore > oldScore, "新文章应该获得更高的热度");
    }

    /**
     * 测试互动质量系数 - 识别异常刷量
     */
    @Test
    public void testInteractionQuality() {
        // 正常互动：赞评比约 2:1
        BlogPostEntity normalPost = createTestPost(100, 100, 50);
        // 异常互动：只有点赞，几乎没有评论（疑似刷赞）
        BlogPostEntity cheatedPost = createTestPost(100, 500, 5);
        
        double normalScore = getHotScore(normalPost);
        double cheatedScore = getHotScore(cheatedPost);
        
        System.out.println("正常互动分数：" + normalScore);
        System.out.println("异常互动分数：" + cheatedScore);
        
        // 验证：虽然 cheatedPost 点赞很多，但由于互动质量差，分数不应该过高
        // 单位互动的效率应该更低
        double normalEfficiency = normalScore / (100 + 100 + 50);
        double cheatedEfficiency = cheatedScore / (100 + 500 + 5);
        
        System.out.println("正常互动效率：" + normalEfficiency);
        System.out.println("异常互动效率：" + cheatedEfficiency);
        
        assertTrue(normalEfficiency > cheatedEfficiency, "正常互动的效率应该更高");
    }

    /**
     * 测试新鲜度加成
     */
    @Test
    public void testFreshnessBonus() {
        // 24 小时内的文章
        BlogPostEntity todayPost = createTestPostWithTime(100, 50, 30, LocalDateTime.now().minusHours(12));
        // 7 天前的文章
        BlogPostEntity weekOldPost = createTestPostWithTime(100, 50, 30, LocalDateTime.now().minusDays(7));
        // 30 天前的文章
        BlogPostEntity monthOldPost = createTestPostWithTime(100, 50, 30, LocalDateTime.now().minusDays(30));
        
        double todayScore = getHotScore(todayPost);
        double weekOldScore = getHotScore(weekOldPost);
        double monthOldScore = getHotScore(monthOldPost);
        
        System.out.println("今日文章分数：" + todayScore);
        System.out.println("7 天前文章分数：" + weekOldScore);
        System.out.println("30 天前文章分数：" + monthOldScore);
        
        // 验证：新鲜度加成生效
        assertTrue(todayScore > weekOldScore, "今日文章应该高于 7 天前");
        assertTrue(weekOldScore > monthOldScore, "7 天前应该高于 30 天前");
    }

    /**
     * 综合测试：模拟真实场景
     */
    @Test
    public void testRealWorldScenario() {
        // 场景 1：高质量新文章（数据适中但很新）
        BlogPostEntity qualityNew = createTestPostWithTime(200, 150, 80, LocalDateTime.now().minusDays(2));
        
        // 场景 2：老牌热门文章（数据很高但时间长）
        BlogPostEntity popularOld = createTestPostWithTime(5000, 3000, 500, LocalDateTime.now().minusDays(90));
        
        // 场景 3：疑似刷量文章（数据异常高但互动不合理）
        BlogPostEntity suspectedCheat = createTestPostWithTime(10000, 8000, 20, LocalDateTime.now().minusDays(5));
        
        double score1 = getHotScore(qualityNew);
        double score2 = getHotScore(popularOld);
        double score3 = getHotScore(suspectedCheat);
        
        System.out.println("\n=== 真实场景测试 ===");
        System.out.println("高质量新文章分数：" + score1);
        System.out.println("老牌热门文章分数：" + score2);
        System.out.println("疑似刷量文章分数：" + score3);
        
        // 验证：
        // 1. 高质量新文章应该有竞争力
        assertTrue(score1 > score2 * 0.5, "新文章应该有一定竞争力");
        
        // 2. 刷量文章的效率应该最低
        double efficiency1 = score1 / (200 + 150 + 80);
        double efficiency2 = score2 / (5000 + 3000 + 500);
        double efficiency3 = score3 / (10000 + 8000 + 20);
        
        System.out.println("新文章效率：" + efficiency1);
        System.out.println("老文章效率：" + efficiency2);
        System.out.println("刷量效率：" + efficiency3);
        
        assertTrue(efficiency3 < efficiency1, "刷量文章的效率应该最低");
    }

    // ===== 辅助方法 =====

    private BlogPostEntity createTestPost(long views, long likes, long comments) {
        return createTestPostWithTime(views, likes, comments, LocalDateTime.now().minusDays(7));
    }

    private BlogPostEntity createTestPostWithTime(long views, long likes, long comments, LocalDateTime publishTime) {
        BlogPostEntity post = new BlogPostEntity();
        post.setViewCount(views);
        post.setLikeCount(likes);
        post.setCommentCount(comments);
        post.setPublishTime(publishTime);
        return post;
    }

    /**
     * 通过反射调用私有方法 calculateHotScore
     */
    private double getHotScore(BlogPostEntity post) {
        try {
            var method = BlogPostService.class.getDeclaredMethod("calculateHotScore", BlogPostEntity.class);
            method.setAccessible(true);
            return (double) method.invoke(blogPostService, post);
        } catch (Exception e) {
            fail("调用 calculateHotScore 方法失败：" + e.getMessage());
            return 0;
        }
    }
}
