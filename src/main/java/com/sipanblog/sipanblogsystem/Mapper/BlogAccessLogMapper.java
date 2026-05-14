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
    
    /**
     * 查询指定时间段内最热门的Top N标签
     */
    @Select("SELECT t.id as tag_id, t.tag_name, COUNT(*) as access_count " +
            "FROM blog_access_log al " +
            "JOIN blog_post bp ON al.post_id = bp.id " +
            "JOIN blog_post_tag_rel ptr ON bp.id = ptr.post_id " +
            "JOIN blog_tag t ON ptr.tag_id = t.id " +
            "WHERE al.access_time >= #{startDate} AND al.access_time <= #{endDate} " +
            "AND bp.status = 2 " +
            "AND bp.deleted = 0 " +
            "AND t.deleted = 0 " +
            "GROUP BY t.id, t.tag_name " +
            "ORDER BY access_count DESC " +
            "LIMIT #{topN}")
    List<Map<String, Object>> selectTopTagsByPeriod(@Param("startDate") LocalDateTime startDate, 
                                                     @Param("endDate") LocalDateTime endDate,
                                                     @Param("topN") Integer topN);
    
    /**
     * 按天统计指定标签的PV和UV
     */
    @Select("SELECT " +
            "  DATE_FORMAT(al.access_time, '%Y-%m-%d') as access_date, " +
            "  COUNT(*) as pv, " +
            "  COUNT(DISTINCT al.user_id) as uv " +
            "FROM blog_access_log al " +
            "JOIN blog_post bp ON al.post_id = bp.id " +
            "JOIN blog_post_tag_rel ptr ON bp.id = ptr.post_id " +
            "WHERE ptr.tag_id = #{tagId} " +
            "AND al.access_time >= #{startDate} AND al.access_time <= #{endDate} " +
            "AND bp.status = 2 " +
            "AND bp.deleted = 0 " +
            "GROUP BY DATE_FORMAT(al.access_time, '%Y-%m-%d') " +
            "ORDER BY access_date")
    List<Map<String, Object>> selectDailyStatsByTag(@Param("tagId") String tagId,
                                                     @Param("startDate") LocalDateTime startDate,
                                                     @Param("endDate") LocalDateTime endDate);
    
    /**
     * 查询用户兴趣迁移数据（桑基图）
     */
    @Select("SELECT " +
            "  t1.tag_name as source_tag, " +
            "  t2.tag_name as target_tag, " +
            "  COUNT(DISTINCT al1.user_id) as migration_count " +
            "FROM (" +
            "  SELECT DISTINCT al.user_id, ptr.tag_id " +
            "  FROM blog_access_log al " +
            "  JOIN blog_post bp ON al.post_id = bp.id " +
            "  JOIN blog_post_tag_rel ptr ON bp.id = ptr.post_id " +
            "  WHERE al.access_time >= #{period1Start} AND al.access_time <= #{period1End} " +
            "  AND al.user_id IS NOT NULL " +
            "  AND bp.status = 2 AND bp.deleted = 0" +
            ") al1 " +
            "JOIN (" +
            "  SELECT DISTINCT al.user_id, ptr.tag_id " +
            "  FROM blog_access_log al " +
            "  JOIN blog_post bp ON al.post_id = bp.id " +
            "  JOIN blog_post_tag_rel ptr ON bp.id = ptr.post_id " +
            "  WHERE al.access_time >= #{period2Start} AND al.access_time <= #{period2End} " +
            "  AND al.user_id IS NOT NULL " +
            "  AND bp.status = 2 AND bp.deleted = 0" +
            ") al2 ON al1.user_id = al2.user_id AND al1.tag_id != al2.tag_id " +
            "JOIN blog_tag t1 ON al1.tag_id = t1.id " +
            "JOIN blog_tag t2 ON al2.tag_id = t2.id " +
            "WHERE t1.deleted = 0 AND t2.deleted = 0 " +
            "GROUP BY t1.tag_name, t2.tag_name " +
            "HAVING migration_count >= #{minUserCount} " +
            "ORDER BY migration_count DESC")
    List<Map<String, Object>> selectInterestMigration(@Param("period1Start") LocalDateTime period1Start,
                                                       @Param("period1End") LocalDateTime period1End,
                                                       @Param("period2Start") LocalDateTime period2Start,
                                                       @Param("period2End") LocalDateTime period2End,
                                                       @Param("minUserCount") Integer minUserCount);
    
    /**
     * 查询标签相关性（共现关系）- XML实现
     */
    List<Map<String, Object>> selectTagCorrelation(@Param("topTagIds") List<String> topTagIds,
                                                    @Param("startDate") LocalDateTime startDate,
                                                    @Param("endDate") LocalDateTime endDate);
    
    /**
     * 按天统计兴趣多样性指数
     */
    @Select("SELECT " +
            "  DATE_FORMAT(al.access_time, '%Y-%m-%d') as access_date, " +
            "  AVG(user_tag_count) as avg_tag_count, " +
            "  AVG(user_entropy) as diversity_index, " +
            "  COUNT(DISTINCT al.user_id) as total_users " +
            "FROM (" +
            "  SELECT " +
            "    tc.user_id, " +
            "    tc.day, " +
            "    tc.user_tag_count, " +
            "    -SUM(tc.tag_ratio * LOG2(CASE WHEN tc.tag_ratio > 0 THEN tc.tag_ratio ELSE 1 END)) as user_entropy " +
            "  FROM (" +
            "    SELECT " +
            "      tag_counts.user_id, " +
            "      tag_counts.day, " +
            "      tag_counts.tag_id, " +
            "      tag_counts.tag_access_count, " +
            "      user_daily_totals.total_tag_access_count, " +
            "      user_distinct_tags.distinct_tag_count as user_tag_count, " +
            "      tag_counts.tag_access_count * 1.0 / user_daily_totals.total_tag_access_count as tag_ratio " +
            "    FROM (" +
            "      SELECT " +
            "        al_inner.user_id, " +
            "        DATE_FORMAT(al_inner.access_time, '%Y-%m-%d') as day, " +
            "        ptr_inner.tag_id, " +
            "        COUNT(*) as tag_access_count " +
            "      FROM blog_access_log al_inner " +
            "      JOIN blog_post bp_inner ON al_inner.post_id = bp_inner.id " +
            "      JOIN blog_post_tag_rel ptr_inner ON bp_inner.id = ptr_inner.post_id " +
            "      WHERE al_inner.access_time >= #{startDate} AND al_inner.access_time <= #{endDate} " +
            "      AND al_inner.user_id IS NOT NULL " +
            "      AND bp_inner.status = 2 AND bp_inner.deleted = 0 " +
            "      GROUP BY al_inner.user_id, DATE_FORMAT(al_inner.access_time, '%Y-%m-%d'), ptr_inner.tag_id" +
            "    ) tag_counts " +
            "    JOIN (" +
            "      SELECT " +
            "        al_total.user_id, " +
            "        DATE_FORMAT(al_total.access_time, '%Y-%m-%d') as day, " +
            "        SUM(tag_cnt.tag_access_count) as total_tag_access_count " +
            "      FROM blog_access_log al_total " +
            "      JOIN blog_post bp_total ON al_total.post_id = bp_total.id " +
            "      JOIN (" +
            "        SELECT " +
            "          al_inner2.user_id, " +
            "          DATE_FORMAT(al_inner2.access_time, '%Y-%m-%d') as day, " +
            "          ptr_inner2.tag_id, " +
            "          COUNT(*) as tag_access_count " +
            "        FROM blog_access_log al_inner2 " +
            "        JOIN blog_post bp_inner2 ON al_inner2.post_id = bp_inner2.id " +
            "        JOIN blog_post_tag_rel ptr_inner2 ON bp_inner2.id = ptr_inner2.post_id " +
            "        WHERE al_inner2.access_time >= #{startDate} AND al_inner2.access_time <= #{endDate} " +
            "        AND al_inner2.user_id IS NOT NULL " +
            "        AND bp_inner2.status = 2 AND bp_inner2.deleted = 0 " +
            "        GROUP BY al_inner2.user_id, DATE_FORMAT(al_inner2.access_time, '%Y-%m-%d'), ptr_inner2.tag_id" +
            "      ) tag_cnt ON al_total.user_id = tag_cnt.user_id " +
            "        AND DATE_FORMAT(al_total.access_time, '%Y-%m-%d') = tag_cnt.day " +
            "      WHERE al_total.access_time >= #{startDate} AND al_total.access_time <= #{endDate} " +
            "      AND al_total.user_id IS NOT NULL " +
            "      AND bp_total.status = 2 AND bp_total.deleted = 0 " +
            "      GROUP BY al_total.user_id, DATE_FORMAT(al_total.access_time, '%Y-%m-%d')" +
            "    ) user_daily_totals ON tag_counts.user_id = user_daily_totals.user_id " +
            "      AND tag_counts.day = user_daily_totals.day " +
            "    JOIN (" +
            "      SELECT " +
            "        al_dist.user_id, " +
            "        DATE_FORMAT(al_dist.access_time, '%Y-%m-%d') as day, " +
            "        COUNT(DISTINCT ptr_dist.tag_id) as distinct_tag_count " +
            "      FROM blog_access_log al_dist " +
            "      JOIN blog_post bp_dist ON al_dist.post_id = bp_dist.id " +
            "      JOIN blog_post_tag_rel ptr_dist ON bp_dist.id = ptr_dist.post_id " +
            "      WHERE al_dist.access_time >= #{startDate} AND al_dist.access_time <= #{endDate} " +
            "      AND al_dist.user_id IS NOT NULL " +
            "      AND bp_dist.status = 2 AND bp_dist.deleted = 0 " +
            "      GROUP BY al_dist.user_id, DATE_FORMAT(al_dist.access_time, '%Y-%m-%d')" +
            "    ) user_distinct_tags ON tag_counts.user_id = user_distinct_tags.user_id " +
            "      AND tag_counts.day = user_distinct_tags.day" +
            "  ) tc " +
            "  GROUP BY tc.user_id, tc.day, tc.user_tag_count" +
            ") daily_data " +
            "JOIN blog_access_log al ON daily_data.user_id = al.user_id " +
            "  AND daily_data.day = DATE_FORMAT(al.access_time, '%Y-%m-%d') " +
            "GROUP BY DATE_FORMAT(al.access_time, '%Y-%m-%d') " +
            "ORDER BY access_date")
    List<Map<String, Object>> selectDailyDiversity(@Param("startDate") LocalDateTime startDate,
                                                    @Param("endDate") LocalDateTime endDate);
}
