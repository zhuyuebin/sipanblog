package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.Entity.SysSensitiveWordEntity;
import com.sipanblog.sipanblogsystem.Mapper.SysSensitiveWordMapper;
import com.sipanblog.sipanblogsystem.Service.SensitiveWordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 敏感词服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SensitiveWordServiceImpl implements SensitiveWordService {
    
    private final SysSensitiveWordMapper sensitiveWordMapper;
    
    @Override
    public List<SysSensitiveWordEntity> getAllEnabledWords() {
        LambdaQueryWrapper<SysSensitiveWordEntity> query = new LambdaQueryWrapper<>();
        query.eq(SysSensitiveWordEntity::getStatus, 1)
             .eq(SysSensitiveWordEntity::getDeleted, 0)
             .orderByAsc(SysSensitiveWordEntity::getRiskLevel);
        return sensitiveWordMapper.selectList(query);
    }
    
    @Override
    public List<SysSensitiveWordEntity> getWordsByCategory(String category) {
        LambdaQueryWrapper<SysSensitiveWordEntity> query = new LambdaQueryWrapper<>();
        query.eq(SysSensitiveWordEntity::getCategory, category)
             .eq(SysSensitiveWordEntity::getStatus, 1)
             .eq(SysSensitiveWordEntity::getDeleted, 0)
             .orderByAsc(SysSensitiveWordEntity::getRiskLevel);
        return sensitiveWordMapper.selectList(query);
    }
    
    @Override
    public Map<String, Double> checkSensitiveWords(String content, double similarityThreshold) {
        Map<String, Double> matchedWords = new HashMap<>();
        
        if (content == null || content.isEmpty()) {
            return matchedWords;
        }
        
        // 获取所有启用的敏感词
        List<SysSensitiveWordEntity> sensitiveWords = getAllEnabledWords();
        
        for (SysSensitiveWordEntity wordEntity : sensitiveWords) {
            String sensitiveWord = wordEntity.getWord();
            
            // 1. 精确匹配
            if (content.contains(sensitiveWord)) {
                matchedWords.put(sensitiveWord, 1.0);
                continue;
            }
            
            // 2. 模糊匹配：使用滑动窗口检查文本中的子串
            int wordLen = sensitiveWord.length();
            int contentLen = content.length();
            
            // 如果敏感词长度大于内容长度，跳过
            if (wordLen > contentLen) {
                continue;
            }
            
            // 根据敏感词长度动态调整相似度阈值
            // 短词（<=3字符）允许更低的相似度，长词要求更高的相似度
            double dynamicThreshold = similarityThreshold;
            if (wordLen <= 3) {
                // 3字符的词，允许1个字符错误，相似度约0.67（2/3）
                // 使用0.66以处理浮点数精度问题
                dynamicThreshold = Math.min(similarityThreshold, 0.66);
            } else if (wordLen <= 5) {
                // 4-5字符的词，允许1-2个字符错误
                dynamicThreshold = Math.min(similarityThreshold, 0.75);
            }
            
            // 滑动窗口遍历内容
            boolean found = false;
            for (int i = 0; i <= contentLen - wordLen; i++) {
                String subStr = content.substring(i, i + wordLen);
                double similarity = calculateSimilarity(sensitiveWord, subStr);
                
                if (similarity >= dynamicThreshold) {
                    matchedWords.put(sensitiveWord, similarity);
                    found = true;
                    break;
                }
            }
            
            // 如果没有找到，尝试更长的窗口（允许插入字符）
            if (!found && wordLen >= 3 && wordLen + 1 <= contentLen) {
                for (int i = 0; i <= contentLen - (wordLen + 1); i++) {
                    String subStr = content.substring(i, i + wordLen + 1);
                    double similarity = calculateSimilarity(sensitiveWord, subStr);
                    
                    if (similarity >= dynamicThreshold) {
                        matchedWords.put(sensitiveWord, similarity);
                        found = true;
                        break;
                    }
                }
            }
            
            // 如果没有找到，尝试更短的窗口（允许删除字符）
            if (!found && wordLen > 3) {
                for (int i = 0; i <= contentLen - (wordLen - 1); i++) {
                    String subStr = content.substring(i, i + wordLen - 1);
                    double similarity = calculateSimilarity(sensitiveWord, subStr);
                    
                    if (similarity >= dynamicThreshold) {
                        matchedWords.put(sensitiveWord, similarity);
                        found = true;
                        break;
                    }
                }
            }
        }
        
        return matchedWords;
    }
    
    /**
     * 计算两个字符串的编辑距离相似度
     * 使用 Levenshtein Distance 算法
     */
    @Override
    public double calculateSimilarity(String str1, String str2) {
        if (str1 == null || str2 == null) {
            return 0.0;
        }
        
        if (str1.equals(str2)) {
            return 1.0;
        }
        
        if (str1.isEmpty() || str2.isEmpty()) {
            return 0.0;
        }
        
        int maxLength = Math.max(str1.length(), str2.length());
        if (maxLength == 0) {
            return 1.0;
        }
        
        int distance = levenshteinDistance(str1, str2);
        return 1.0 - ((double) distance / maxLength);
    }
    
    /**
     * 计算 Levenshtein 编辑距离
     */
    private int levenshteinDistance(String str1, String str2) {
        int m = str1.length();
        int n = str2.length();
        
        // 创建二维数组存储编辑距离
        int[][] dp = new int[m + 1][n + 1];
        
        // 初始化边界条件
        for (int i = 0; i <= m; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= n; j++) {
            dp[0][j] = j;
        }
        
        // 填充dp表
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                int cost = (str1.charAt(i - 1) == str2.charAt(j - 1)) ? 0 : 1;
                
                dp[i][j] = Math.min(
                    Math.min(
                        dp[i - 1][j] + 1,      // 删除
                        dp[i][j - 1] + 1       // 插入
                    ),
                    dp[i - 1][j - 1] + cost    // 替换
                );
            }
        }
        
        return dp[m][n];
    }
}
