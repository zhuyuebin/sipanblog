package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Service.SensitiveWordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

/**
 * 敏感词模糊匹配测试
 */
@SpringBootTest
public class SensitiveWordFuzzyMatchTest {
    
    @Autowired
    private SensitiveWordService sensitiveWordService;
    
    @Test
    public void testFuzzyMatch() {
        System.out.println("========== 敏感词模糊匹配测试 ==========");
        
        // 测试用例1：精确匹配
        String content1 = "学编程加微信123456";
        Map<String, Double> result1 = sensitiveWordService.checkSensitiveWords(content1, 0.8);
        System.out.println("\n测试1 - 精确匹配:");
        System.out.println("内容: " + content1);
        System.out.println("匹配结果: " + result1);
        
        // 测试用例2：模糊匹配（错别字）
        String content2 = "学编成加微123456";
        Map<String, Double> result2 = sensitiveWordService.checkSensitiveWords(content2, 0.8);
        System.out.println("\n测试2 - 模糊匹配（错别字）:");
        System.out.println("内容: " + content2);
        System.out.println("匹配结果: " + result2);
        
        // 测试用例3：模糊匹配（同音字）
        String content3 = "学习编程加威信";
        Map<String, Double> result3 = sensitiveWordService.checkSensitiveWords(content3, 0.8);
        System.out.println("\n测试3 - 模糊匹配（同音字）:");
        System.out.println("内容: " + content3);
        System.out.println("匹配结果: " + result3);
        
        // 测试用例4：正常评论（不应匹配）
        String content4 = "这篇文章写得很好，学到了很多知识";
        Map<String, Double> result4 = sensitiveWordService.checkSensitiveWords(content4, 0.8);
        System.out.println("\n测试4 - 正常评论:");
        System.out.println("内容: " + content4);
        System.out.println("匹配结果: " + result4);
        
        // 测试用例5：多个敏感词
        String content5 = "兼职刷单赚钱，优惠促销活动";
        Map<String, Double> result5 = sensitiveWordService.checkSensitiveWords(content5, 0.8);
        System.out.println("\n测试5 - 多个敏感词:");
        System.out.println("内容: " + content5);
        System.out.println("匹配结果: " + result5);
        
        // 测试用例6：相似度计算测试
        System.out.println("\n========== 相似度计算测试 ==========");
        double sim1 = sensitiveWordService.calculateSimilarity("加微信", "加微");
        System.out.println("'加微信' vs '加微' 相似度: " + sim1);
        
        double sim2 = sensitiveWordService.calculateSimilarity("加微信", "加微信");
        System.out.println("'加微信' vs '加微信' 相似度: " + sim2);
        
        double sim3 = sensitiveWordService.calculateSimilarity("加微信", "加微新");
        System.out.println("'加微信' vs '加微新' 相似度: " + sim3);
        
        double sim4 = sensitiveWordService.calculateSimilarity("学编程", "学编成");
        System.out.println("'学编程' vs '学编成' 相似度: " + sim4);
    }
}
