package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sipanblog.sipanblogsystem.Entity.BlogAccessLogEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 博客访问日志 Mapper
 */
@Mapper
public interface BlogAccessLogMapper extends BaseMapper<BlogAccessLogEntity> {

    /**
     * 统计指定日期范围内的 PV（访问次数）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return PV 数量
     */
    @Select("SELECT COUNT(*) FROM blog_access_log WHERE access_time >= #{startDate} AND access_time < #{endDate}")
    Long countPvByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    /**
     * 统计指定日期范围内的 UV（独立访客数，按 user_id 去重）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return UV 数量
     */
    @Select("SELECT COUNT(DISTINCT user_id) FROM blog_access_log WHERE user_id IS NOT NULL AND access_time >= #{startDate} AND access_time < #{endDate}")
    Long countUvByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    /**
     * 统计指定日期范围内的总访问 IP 数（按 ip_address 去重）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return IP 数量
     */
    @Select("SELECT COUNT(DISTINCT ip_address) FROM blog_access_log WHERE access_time >= #{startDate} AND access_time < #{endDate}")
    Long countIpByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    /**
     * 获取最近 N 天的每日 PV 和 UV 统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 每日统计数据列表
     */
    @Select("SELECT " +
            "  DATE_FORMAT(access_time, '%Y-%m-%d') as date, " +
            "  COUNT(*) as pv_count, " +
            "  COUNT(DISTINCT user_id) as uv_count " +
            "FROM blog_access_log " +
            "WHERE access_time >= #{startDate} AND access_time < #{endDate} " +
            "GROUP BY DATE_FORMAT(access_time, '%Y-%m-%d') " +
            "ORDER BY date")
    List<Map<String, Object>> getDailyStats(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}
