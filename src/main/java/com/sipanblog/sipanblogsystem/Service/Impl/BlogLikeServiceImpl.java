package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.BlogLikeRecordVO;
import com.sipanblog.sipanblogsystem.DTO.LikeActionDTO;
import com.sipanblog.sipanblogsystem.Entity.BlogLikeRecordEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogPostEntity;
import com.sipanblog.sipanblogsystem.Enum.LikeTargetTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.BlogLikeRecordMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogPostMapper;
import com.sipanblog.sipanblogsystem.Service.BlogLikeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 点赞服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlogLikeServiceImpl implements BlogLikeService {

    private final BlogLikeRecordMapper likeRecordMapper;
    private final BlogPostMapper blogPostMapper;
    private final com.sipanblog.sipanblogsystem.Mapper.BlogCommentMapper blogCommentMapper;
    
    // 防刷限制：记录用户最近操作时间，防止频繁点击
    private final ConcurrentHashMap<String, LocalDateTime> userLastOperateTime = new ConcurrentHashMap<>();
    
    // 防刷限制：最小操作间隔（毫秒）
    private static final long MIN_OPERATE_INTERVAL_MS = 1000; // 1 秒

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LikeActionDTO toggleLike(String userId, Integer targetType, String targetId) {
        try {
            // 防刷校验：检查操作频率
            checkOperateFrequency(userId, targetType, targetId);
            
            // 检查是否已点赞（包括软删除的记录）
            Boolean existed = likeRecordMapper.isLiked(userId, targetType, targetId);

            if (Boolean.TRUE.equals(existed)) {
                // 取消点赞：软删除点赞记录（保留记录以便审计）
                // MyBatis-Plus 会自动执行 UPDATE blog_like_record SET deleted=1 WHERE ...
                likeRecordMapper.delete(
                    Wrappers.<BlogLikeRecordEntity>lambdaQuery()
                        .eq(BlogLikeRecordEntity::getUserId, userId)
                        .eq(BlogLikeRecordEntity::getTargetType, targetType)
                        .eq(BlogLikeRecordEntity::getTargetId, targetId)
                );

                // 减少点赞数
                decreaseLikeCount(targetType, targetId);

                Long totalLikes = countLikes(targetType, targetId);
                log.info("用户 {} 取消点赞，目标类型：{}, 目标 ID: {}, 当前总点赞数：{}", userId, targetType, targetId, totalLikes);
                return new LikeActionDTO(false, totalLikes, "已取消点赞");
            } else {
                // 点赞：先检查并清理软删除记录，再新增
                synchronized (this) {
                    // 双重检查锁，防止并发问题
                    existed = likeRecordMapper.isLiked(userId, targetType, targetId);
                    if (Boolean.TRUE.equals(existed)) {
                        // 已经被其他请求点赞了，直接返回
                        Long totalLikes = countLikes(targetType, targetId);
                        return new LikeActionDTO(true, totalLikes, "点赞成功");
                    }
                    
                    // 【关键】物理删除所有历史记录（包括软删除的），避免唯一索引冲突
                    likeRecordMapper.physicalDeleteByUserTarget(userId, targetType, targetId);
                    
                    // 新增点赞记录
                    BlogLikeRecordEntity record = new BlogLikeRecordEntity();
                    record.setUserId(userId);
                    record.setTargetType(LikeTargetTypeEnum.getEnumByValue(targetType));
                    record.setTargetId(targetId);
                    
                    likeRecordMapper.insert(record);

                    // 增加点赞数
                    increaseLikeCount(targetType, targetId);

                    // 更新操作时间
                    updateLastOperateTime(userId, targetType, targetId);

                    Long totalLikes = countLikes(targetType, targetId);
                    log.info("用户 {} 点赞成功，目标类型：{}, 目标 ID: {}, 当前总点赞数：{}", userId, targetType, targetId, totalLikes);
                    return new LikeActionDTO(true, totalLikes, "点赞成功");
                }
            }
        } catch (Exception e) {
            // 记录错误日志
            log.error("点赞操作失败：userId={}, targetType={}, targetId={}", userId, targetType, targetId, e);
            throw new RuntimeException("点赞操作失败：" + e.getMessage(), e);
        }
    }

    @Override
    public Long countLikes(Integer targetType, String targetId) {
        return likeRecordMapper.countLikes(targetType, targetId);
    }

    @Override
    public Boolean isLiked(String userId, Integer targetType, String targetId) {
        return likeRecordMapper.isLiked(userId, targetType, targetId);
    }

    @Override
    public Page<BlogLikeRecordVO> listLikeRecords(Integer pageNum, Integer pageSize, Integer targetType, String usernameKeyword) {
        Page<BlogLikeRecordVO> page = new Page<>(pageNum, pageSize);
        return likeRecordMapper.selectLikeRecordList(page, targetType, usernameKeyword);
    }

    @Override
    public Long getTotalLikeCount() {
        return likeRecordMapper.countTotalLikes();
    }

    /**
     * 增加点赞数量
     */
    private void increaseLikeCount(Integer targetType, String targetId) {
        if (LikeTargetTypeEnum.POST.getValue().equals(targetType)) {
            // 文章点赞
            com.sipanblog.sipanblogsystem.Entity.BlogPostEntity post = blogPostMapper.selectById(targetId);
            if (post != null) {
                Long currentCount = post.getLikeCount() == null ? 0 : post.getLikeCount();
                post.setLikeCount(currentCount + 1);
                blogPostMapper.updateById(post);
            }
        } else if (LikeTargetTypeEnum.COMMENT.getValue().equals(targetType)) {
            // 评论点赞
            com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity comment = blogCommentMapper.selectById(targetId);
            if (comment != null) {
                Long currentCount = comment.getLikeCount() == null ? 0 : comment.getLikeCount();
                comment.setLikeCount(currentCount + 1);
                blogCommentMapper.updateById(comment);
            }
        }
    }

    /**
     * 减少点赞数量
     */
    private void decreaseLikeCount(Integer targetType, String targetId) {
        if (LikeTargetTypeEnum.POST.getValue().equals(targetType)) {
            // 文章取消点赞
            com.sipanblog.sipanblogsystem.Entity.BlogPostEntity post = blogPostMapper.selectById(targetId);
            if (post != null && post.getLikeCount() != null && post.getLikeCount() > 0) {
                post.setLikeCount(post.getLikeCount() - 1);
                blogPostMapper.updateById(post);
            }
        } else if (LikeTargetTypeEnum.COMMENT.getValue().equals(targetType)) {
            // 评论取消点赞
            com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity comment = blogCommentMapper.selectById(targetId);
            if (comment != null && comment.getLikeCount() != null && comment.getLikeCount() > 0) {
                comment.setLikeCount(comment.getLikeCount() - 1);
                blogCommentMapper.updateById(comment);
            }
        }
    }
    
    /**
     * 检查操作频率（防刷）
     */
    private void checkOperateFrequency(String userId, Integer targetType, String targetId) {
        String key = buildOperateKey(userId, targetType, targetId);
        LocalDateTime lastTime = userLastOperateTime.get(key);
        
        if (lastTime != null) {
            Duration duration = Duration.between(lastTime, LocalDateTime.now());
            if (duration.toMillis() < MIN_OPERATE_INTERVAL_MS) {
                log.warn("用户 {} 操作过于频繁，目标类型：{}, 目标 ID: {}", userId, targetType, targetId);
                throw new RuntimeException("操作过于频繁，请稍后再试");
            }
        }
    }
    
    /**
     * 更新操作时间
     */
    private void updateLastOperateTime(String userId, Integer targetType, String targetId) {
        String key = buildOperateKey(userId, targetType, targetId);
        userLastOperateTime.put(key, LocalDateTime.now());
    }
    
    /**
     * 构建操作缓存键
     */
    private String buildOperateKey(String userId, Integer targetType, String targetId) {
        return String.format("%s:%s:%s", userId, targetType, targetId);
    }
}
