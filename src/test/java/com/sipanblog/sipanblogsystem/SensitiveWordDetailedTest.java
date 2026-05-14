package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Service.SensitiveWordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

/**
 * 敏感词模糊匹配详细测试
 */
@SpringBootTest
public class SensitiveWordDetailedTest {
    
    @Autowired
    private SensitiveWordService sensitiveWordService;
    
    @Test
    public void testSpecificCase() {
        System.out.println("========== 特定案例测试 ==========");
        
        // 测试"加威信"是否能匹配"加微信"
        String content = "加威信";
        Map<String, Double> result = sensitiveWordService.checkSensitiveWords(content, 0.8);
        System.out.println("内容: " + content);
        System.out.println("匹配结果: " + result);
        
        // 直接计算相似度
        double similarity = sensitiveWordService.calculateSimilarity("加微信", "加威信");
        System.out.println("'加微信' vs '加威信' 相似度: " + similarity);
        
        // 测试完整句子
        String content2 = "学习编程加威信";
        Map<String, Double> result2 = sensitiveWordService.checkSensitiveWords(content2, 0.8);
        System.out.println("\n内容: " + content2);
        System.out.println("匹配结果: " + result2);
    }
}
