package com.sipanblog.sipanblogsystem.Service;

import com.sipanblog.sipanblogsystem.DTO.RecommendPostDTO;

import java.util.List;

/**
 * 文章推荐服务接口
 */
public interface RecommendService {
    
    /**
     * 获取个性化推荐文章列表
     * 
     * @param userId 用户ID（如果为null则返回热门推荐）
     * @param limit  推荐数量
     * @return 推荐文章列表
     */
    List<RecommendPostDTO> getRecommendations(String userId, Integer limit);
    
    /**
     * 清除用户推荐缓存
     * 
     * @param userId 用户ID
     */
    void clearUserCache(String userId);
    
    /**
     * 清除所有推荐缓存
     */
    void clearAllCache();
}
