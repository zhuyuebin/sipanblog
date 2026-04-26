package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.BlogLikeRecordVO;
import com.sipanblog.sipanblogsystem.DTO.LikeActionDTO;

/**
 * 点赞服务接口
 */
public interface BlogLikeService {

    /**
     * 点赞（如果已点赞则取消）
     * @param userId 用户 ID
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return 点赞操作结果
     */
    LikeActionDTO toggleLike(String userId, Integer targetType, String targetId);

    /**
     * 统计点赞数量
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return 点赞数量
     */
    Long countLikes(Integer targetType, String targetId);

    /**
     * 检查用户是否已点赞
     * @param userId 用户 ID
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return true-已点赞，false-未点赞
     */
    Boolean isLiked(String userId, Integer targetType, String targetId);

    /**
     * 分页查询点赞记录列表（管理端）
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param targetType 目标类型（可选）
     * @param usernameKeyword 用户名关键词（可选）
     * @return 分页结果
     */
    Page<BlogLikeRecordVO> listLikeRecords(Integer pageNum, Integer pageSize, Integer targetType, String usernameKeyword);

    /**
     * 统计所有点赞记录总数（用于管理端展示）
     * @return 总点赞数
     */
    Long getTotalLikeCount();
}
