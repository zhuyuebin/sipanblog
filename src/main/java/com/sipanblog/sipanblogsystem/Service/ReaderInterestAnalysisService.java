package com.sipanblog.sipanblogsystem.Service;

import com.sipanblog.sipanblogsystem.VO.*;

import java.util.List;
import java.util.Map;

/**
 * 读者兴趣分析服务接口
 */
public interface ReaderInterestAnalysisService {
    
    /**
     * 获取标签热度趋势
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param topN 返回前N个热门标签
     * @return 标签热度趋势列表
     */
    List<InterestTrendVO> getTagHeatTrend(String startDate, String endDate, Integer topN);
    
    /**
     * 获取用户兴趣迁移数据（桑基图）
     * @param period1Start 时间段1开始
     * @param period1End 时间段1结束
     * @param period2Start 时间段2开始
     * @param period2End 时间段2结束
     * @param minUserCount 最小用户数阈值（过滤小样本）
     * @return 兴趣迁移数据列表
     */
    List<InterestMigrationVO> getInterestMigration(String period1Start, String period1End, 
                                                    String period2Start, String period2End,
                                                    Integer minUserCount);
    
    /**
     * 获取标签相关性矩阵（热力图）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param topN 返回前N个热门标签的相关性
     * @return 标签相关性列表
     */
    List<TagCorrelationVO> getTagCorrelationMatrix(String startDate, String endDate, Integer topN);
    
    /**
     * 获取用户兴趣多样性指数
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 兴趣多样性数据
     */
    InterestDiversityVO getInterestDiversityIndex(String startDate, String endDate);
}
