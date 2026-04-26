package com.sipanblog.sipanblogsystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.BlogLikeRecordVO;
import com.sipanblog.sipanblogsystem.Entity.BlogLikeRecordEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 点赞记录表 Mapper
 */
@Mapper
public interface BlogLikeRecordMapper extends BaseMapper<BlogLikeRecordEntity> {

    /**
     * 统计文章或评论的点赞数量
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return 点赞数量
     */
    Long countLikes(@Param("targetType") Integer targetType, @Param("targetId") String targetId);

    /**
     * 检查用户是否已点赞
     * @param userId 用户 ID
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return 是否存在点赞记录
     */
    Boolean isLiked(@Param("userId") String userId, 
                    @Param("targetType") Integer targetType, 
                    @Param("targetId") String targetId);

    /**
     * 分页查询点赞记录列表（包含用户名和文章标题）
     * @param page 分页对象
     * @param targetType 目标类型（可选）
     * @param usernameKeyword 用户名关键词（可选）
     * @return 点赞记录 VO 列表
     */
    Page<BlogLikeRecordVO> selectLikeRecordList(Page<BlogLikeRecordVO> page,
                                                 @Param("targetType") Integer targetType,
                                                 @Param("usernameKeyword") String usernameKeyword);

    /**
     * 统计所有点赞记录总数
     * @return 总点赞数
     */
    Long countTotalLikes();
    
    /**
     * 物理删除点赞记录（不包括软删除过滤）
     * @param userId 用户 ID
     * @param targetType 目标类型
     * @param targetId 目标 ID
     * @return 删除的记录数
     */
    @Delete("DELETE FROM blog_like_record WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int physicalDeleteByUserTarget(@Param("userId") String userId,
                                    @Param("targetType") Integer targetType,
                                    @Param("targetId") String targetId);
    
    /**
     * 统计指定日期范围内的点赞数量
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 点赞数量
     */
    Long countLikesByDateRange(@Param("startTime") java.time.LocalDateTime startTime,
                                @Param("endTime") java.time.LocalDateTime endTime);
    
    /**
     * 获取最近7天每日的点赞统计数据
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 每日统计数据列表，每个元素包含 date 和 likeCount
     */
    java.util.List<java.util.Map<String, Object>> getDailyLikeStats(@Param("startTime") java.time.LocalDateTime startTime,
                                                                     @Param("endTime") java.time.LocalDateTime endTime);
}
