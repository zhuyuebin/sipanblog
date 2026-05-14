package com.sipanblog.sipanblogsystem.Service;

import com.sipanblog.sipanblogsystem.Entity.SysSensitiveWordEntity;

import java.util.List;
import java.util.Map;

/**
 * 敏感词服务接口
 */
public interface SensitiveWordService {
    
    /**
     * 获取所有启用的敏感词列表
     */
    List<SysSensitiveWordEntity> getAllEnabledWords();
    
    /**
     * 根据分类获取敏感词列表
     */
    List<SysSensitiveWordEntity> getWordsByCategory(String category);
    
    /**
     * 检查文本中是否包含敏感词（支持模糊匹配）
     * @param content 待检查的文本
     * @param similarityThreshold 相似度阈值（0-1之间，默认0.8）
     * @return 匹配到的敏感词及其相似度
     */
    Map<String, Double> checkSensitiveWords(String content, double similarityThreshold);
    
    /**
     * 计算两个字符串的编辑距离相似度
     * @param str1 字符串1
     * @param str2 字符串2
     * @return 相似度（0-1之间）
     */
    double calculateSimilarity(String str1, String str2);
}
