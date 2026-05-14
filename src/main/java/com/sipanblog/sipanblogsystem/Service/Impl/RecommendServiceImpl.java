package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.DTO.RecommendPostDTO;
import com.sipanblog.sipanblogsystem.Entity.*;
import com.sipanblog.sipanblogsystem.Enum.LikeTargetTypeEnum;
import com.sipanblog.sipanblogsystem.Enum.PostStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.*;
import com.sipanblog.sipanblogsystem.Service.RecommendService;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 文章推荐服务实现
 * 基于余弦相似度的个性化推荐算法
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendServiceImpl implements RecommendService {

    private final BlogPostMapper blogPostMapper;
    private final BlogTagMapper blogTagMapper;
    private final BlogPostTagRelMapper blogPostTagRelMapper;
    private final BlogLikeRecordMapper blogLikeRecordMapper;
    private final BlogCommentMapper blogCommentMapper;
    private final BlogAccessLogMapper blogAccessLogMapper;
    private final UsrRegisterMapper usrRegisterMapper;
    private final StringRedisTemplate redisTemplate;
    private final JwtUtil jwtUtil;

    // Redis缓存配置
    private static final String CACHE_KEY_PREFIX = "recommend:user:";
    private static final String CACHE_KEY_HOT = "recommend:hot";
    private static final String CACHE_KEY_HOT_EXCLUDE = "recommend:hot:exclude:";  // 排除特定用户的热门推荐缓存
    private static final Duration CACHE_TTL = Duration.ofMinutes(30); // 缓存30分钟
    private static final int BEHAVIOR_DAYS = 30; // 取最近30天的行为数据

    // 行为权重
    private static final double WEIGHT_LIKE = 3.0;    // 点赞权重
    private static final double WEIGHT_COMMENT = 2.0; // 评论权重
    private static final double WEIGHT_VIEW = 1.0;    // 浏览权重

    @Override
    public List<RecommendPostDTO> getRecommendations(String userId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }

        // 1. 尝试从Redis缓存获取
        if (userId != null) {
            String cacheKey = CACHE_KEY_PREFIX + userId;
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.info("命中推荐缓存: userId={}", userId);
                return parseCachedRecommendations(cached, limit);
            }
        }

        // 2. 缓存未命中，计算推荐
        List<RecommendPostDTO> recommendations;
        if (userId == null) {
            // 未登录用户：返回热门推荐
            recommendations = getHotRecommendations(limit);
        } else {
            // 已登录用户：个性化推荐
            recommendations = getPersonalizedRecommendations(userId, limit);
        }

        // 3. 存入Redis缓存
        if (userId != null && !recommendations.isEmpty()) {
            String cacheKey = CACHE_KEY_PREFIX + userId;
            redisTemplate.opsForValue().set(cacheKey, serializeRecommendations(recommendations), CACHE_TTL);
            log.info("推荐结果已缓存: userId={}, count={}", userId, recommendations.size());
        }

        return recommendations;
    }

    @Override
    public void clearUserCache(String userId) {
        if (userId != null) {
            // 清除个性化推荐缓存
            String cacheKey = CACHE_KEY_PREFIX + userId;
            redisTemplate.delete(cacheKey);
            log.info("清除用户推荐缓存: userId={}", userId);
            
            // 清除该用户的热门推荐缓存（排除该用户的）
            String hotCacheKey = CACHE_KEY_HOT_EXCLUDE + userId;
            redisTemplate.delete(hotCacheKey);
            log.info("清除用户热门推荐缓存: userId={}", userId);
        }
    }

    @Override
    public void clearAllCache() {
        // 清除所有用户推荐缓存
        Set<String> keys = redisTemplate.keys(CACHE_KEY_PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
            log.info("清除所有推荐缓存，共 {} 个", keys.size());
        }
        
        // 清除所有排除用户的热门推荐缓存
        Set<String> hotExcludeKeys = redisTemplate.keys(CACHE_KEY_HOT_EXCLUDE + "*");
        if (hotExcludeKeys != null && !hotExcludeKeys.isEmpty()) {
            redisTemplate.delete(hotExcludeKeys);
            log.info("清除排除用户热门推荐缓存，共 {} 个", hotExcludeKeys.size());
        }
        
        // 清除全局热门推荐缓存
        redisTemplate.delete(CACHE_KEY_HOT);
        log.info("清除全局热门推荐缓存");
    }

    /**
     * 获取个性化推荐（基于余弦相似度）
     */
    private List<RecommendPostDTO> getPersonalizedRecommendations(String userId, int limit) {
        log.info("开始计算个性化推荐: userId={}", userId);

        // 1. 构建用户兴趣向量
        Map<String, Double> userVector = buildUserInterestVector(userId);
        if (userVector.isEmpty()) {
            log.info("用户无行为数据，返回热门推荐: userId={}", userId);
            return getHotRecommendations(limit, userId);  // 传入userId以排除自己的文章
        }

        log.info("用户兴趣向量: {}", userVector);

        // 2. 获取所有候选文章（已发布）
        List<BlogPostEntity> candidatePosts = getCandidatePosts(userId);
        if (candidatePosts.isEmpty()) {
            log.warn("无候选文章: userId={}", userId);
            return Collections.emptyList();
        }

        // 3. 计算每篇文章的相似度
        List<ScoredPost> scoredPosts = new ArrayList<>();
        for (BlogPostEntity post : candidatePosts) {
            // 获取文章标签向量
            Map<String, Double> articleVector = getArticleTagVector(post.getId());
            if (articleVector.isEmpty()) {
                continue; // 跳过无标签的文章
            }

            // 计算余弦相似度
            double similarity = cosineSimilarity(userVector, articleVector);
            
            // 找出匹配的标签（用于推荐理由）
            List<String> matchedTags = findMatchedTags(userVector, articleVector);

            scoredPosts.add(new ScoredPost(post, similarity, matchedTags));
        }

        // 4. 按相似度排序，取Top-N
        scoredPosts.sort((a, b) -> Double.compare(b.getSimilarity(), a.getSimilarity()));
        List<ScoredPost> topPosts = scoredPosts.stream()
                .limit(limit)
                .collect(Collectors.toList());

        // 5. 转换为DTO
        return topPosts.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * 获取热门推荐（用于未登录用户或冷启动）
     */
    private List<RecommendPostDTO> getHotRecommendations(int limit) {
        return getHotRecommendations(limit, null);
    }

    /**
     * 获取热门推荐（可指定排除的用户ID）
     */
    private List<RecommendPostDTO> getHotRecommendations(int limit, String excludeUserId) {
        log.info("获取热门推荐: limit={}, excludeUserId={}", limit, excludeUserId);

        // 尝试从Redis缓存获取热门推荐
        String cacheKey;
        if (excludeUserId != null && !excludeUserId.isEmpty()) {
            // 有排除用户时，使用单独的缓存key
            cacheKey = CACHE_KEY_HOT_EXCLUDE + excludeUserId;
        } else {
            // 无排除用户时，使用全局缓存key
            cacheKey = CACHE_KEY_HOT;
        }
        
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return parseCachedRecommendations(cached, limit);
        }

        // 查询热门文章（按热度分数排序）
        LambdaQueryWrapper<BlogPostEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogPostEntity::getStatus, PostStatusEnum.PUBLISHED);
        
        // 排除指定用户的文章
        if (excludeUserId != null && !excludeUserId.isEmpty()) {
            wrapper.ne(BlogPostEntity::getUserId, excludeUserId);
        }
        
        wrapper.orderByDesc(BlogPostEntity::getViewCount)
                .last("LIMIT " + limit);

        List<BlogPostEntity> posts = blogPostMapper.selectList(wrapper);

        List<RecommendPostDTO> recommendations = posts.stream()
                .map(this::convertToHotDTO)
                .collect(Collectors.toList());

        // 缓存热门推荐（10分钟）
        redisTemplate.opsForValue().set(cacheKey, serializeRecommendations(recommendations), Duration.ofMinutes(10));

        return recommendations;
    }

    /**
     * 构建用户兴趣向量
     * 基于用户的行为（点赞、评论、浏览）和文章标签
     */
    private Map<String, Double> buildUserInterestVector(String userId) {
        Map<String, Double> userVector = new HashMap<>();
        LocalDateTime cutoffTime = LocalDateTime.now().minusDays(BEHAVIOR_DAYS);

        // 1. 获取点赞的文章标签（权重3）
        List<BlogLikeRecordEntity> likes = blogLikeRecordMapper.selectList(
                new LambdaQueryWrapper<BlogLikeRecordEntity>()
                        .eq(BlogLikeRecordEntity::getUserId, userId)
                        .eq(BlogLikeRecordEntity::getTargetType, LikeTargetTypeEnum.POST)
        );

        for (BlogLikeRecordEntity like : likes) {
            addTagWeights(userVector, like.getTargetId(), WEIGHT_LIKE, cutoffTime);
        }

        // 2. 获取评论的文章标签（权重2）
        List<BlogCommentEntity> comments = blogCommentMapper.selectList(
                new LambdaQueryWrapper<BlogCommentEntity>()
                        .eq(BlogCommentEntity::getUserId, userId)
        );

        for (BlogCommentEntity comment : comments) {
            addTagWeights(userVector, comment.getPostId(), WEIGHT_COMMENT, cutoffTime);
        }

        // 3. 获取浏览的文章标签（权重1）
        List<BlogAccessLogEntity> accessLogs = blogAccessLogMapper.selectList(
                new LambdaQueryWrapper<BlogAccessLogEntity>()
                        .eq(BlogAccessLogEntity::getUserId, userId)
                        .ge(BlogAccessLogEntity::getAccessTime, cutoffTime)
        );

        for (BlogAccessLogEntity log : accessLogs) {
            addTagWeights(userVector, log.getPostId(), WEIGHT_VIEW, cutoffTime);
        }

        return userVector;
    }

    /**
     * 为文章添加标签权重到用户向量
     */
    private void addTagWeights(Map<String, Double> userVector, String postId, double baseWeight, LocalDateTime cutoffTime) {
        // 查询文章标签
        List<BlogPostTagRelEntity> tagRels = blogPostTagRelMapper.selectList(
                new LambdaQueryWrapper<BlogPostTagRelEntity>()
                        .eq(BlogPostTagRelEntity::getPostId, postId)
        );

        // 获取标签名称
        for (BlogPostTagRelEntity rel : tagRels) {
            BlogTagEntity tag = blogTagMapper.selectById(rel.getTagId());
            if (tag != null) {
                String tagName = tag.getTagName();
                userVector.merge(tagName, baseWeight, Double::sum);
            }
        }
    }

    /**
     * 获取文章标签向量
     */
    private Map<String, Double> getArticleTagVector(String postId) {
        Map<String, Double> vector = new HashMap<>();

        List<BlogPostTagRelEntity> tagRels = blogPostTagRelMapper.selectList(
                new LambdaQueryWrapper<BlogPostTagRelEntity>()
                        .eq(BlogPostTagRelEntity::getPostId, postId)
        );

        for (BlogPostTagRelEntity rel : tagRels) {
            BlogTagEntity tag = blogTagMapper.selectById(rel.getTagId());
            if (tag != null) {
                vector.put(tag.getTagName(), 1.0);
            }
        }

        return vector;
    }

    /**
     * 计算余弦相似度
     * cos(θ) = (A·B) / (||A|| × ||B||)
     */
    private double cosineSimilarity(Map<String, Double> vectorA, Map<String, Double> vectorB) {
        if (vectorA.isEmpty() || vectorB.isEmpty()) {
            return 0.0;
        }

        // 计算点积
        double dotProduct = 0.0;
        for (String key : vectorA.keySet()) {
            if (vectorB.containsKey(key)) {
                dotProduct += vectorA.get(key) * vectorB.get(key);
            }
        }

        // 计算模长
        double normA = vectorA.values().stream()
                .mapToDouble(v -> v * v)
                .sum();
        normA = Math.sqrt(normA);

        double normB = vectorB.values().stream()
                .mapToDouble(v -> v * v)
                .sum();
        normB = Math.sqrt(normB);

        // 计算余弦相似度
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        return dotProduct / (normA * normB);
    }

    /**
     * 获取候选文章（排除用户自己的文章和已读过的）
     */
    private List<BlogPostEntity> getCandidatePosts(String userId) {
        LambdaQueryWrapper<BlogPostEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogPostEntity::getStatus, PostStatusEnum.PUBLISHED)
                .ne(BlogPostEntity::getUserId, userId) // 排除自己的文章
                .orderByDesc(BlogPostEntity::getCreateTime)
                .last("LIMIT 100"); // 限制候选集大小

        return blogPostMapper.selectList(wrapper);
    }

    /**
     * 找出匹配的标签（用户兴趣和文章标签的交集）
     */
    private List<String> findMatchedTags(Map<String, Double> userVector, Map<String, Double> articleVector) {
        List<String> matched = new ArrayList<>();
        for (String tag : articleVector.keySet()) {
            if (userVector.containsKey(tag)) {
                matched.add(tag);
            }
        }
        return matched;
    }

    /**
     * 转换为DTO
     */
    private RecommendPostDTO convertToDTO(ScoredPost scoredPost) {
        BlogPostEntity post = scoredPost.getPost();
        RecommendPostDTO dto = new RecommendPostDTO();
        dto.setPostId(post.getId());
        dto.setTitle(post.getTitle());
        dto.setSummary(post.getSummary());
        dto.setSimilarityScore(Math.round(scoredPost.getSimilarity() * 100.0) / 100.0); // 保留2位小数
        dto.setReason(String.join(", ", scoredPost.getMatchedTags()));
        dto.setViewCount(post.getViewCount());
        dto.setLikeCount(post.getLikeCount());
        dto.setCommentCount(post.getCommentCount());
        dto.setCreateTime(post.getCreateTime().toString());

        // 获取作者信息
        UsrRegisterEntity author = usrRegisterMapper.selectById(post.getUserId());
        if (author != null) {
            dto.setAuthorName(author.getNickname());
            // usr_register 表没有 avatar 字段，暂时设置为空
            dto.setAuthorAvatar("");
        }

        return dto;
    }

    /**
     * 转换为热门推荐DTO
     */
    private RecommendPostDTO convertToHotDTO(BlogPostEntity post) {
        RecommendPostDTO dto = new RecommendPostDTO();
        dto.setPostId(post.getId());
        dto.setTitle(post.getTitle());
        dto.setSummary(post.getSummary());
        dto.setSimilarityScore(0.0); // 热门推荐无相似度
        dto.setReason("热门");
        dto.setViewCount(post.getViewCount());
        dto.setLikeCount(post.getLikeCount());
        dto.setCommentCount(post.getCommentCount());
        dto.setCreateTime(post.getCreateTime().toString());

        UsrRegisterEntity author = usrRegisterMapper.selectById(post.getUserId());
        if (author != null) {
            dto.setAuthorName(author.getNickname());
            // usr_register 表没有 avatar 字段，暂时设置为空
            dto.setAuthorAvatar("");
        }

        return dto;
    }

    /**
     * 序列化推荐结果为JSON字符串
     */
    private String serializeRecommendations(List<RecommendPostDTO> recommendations) {
        // 简单序列化（实际项目中可使用Jackson或FastJSON）
        return recommendations.stream()
                .map(dto -> String.format("%s|%s|%s|%.2f|%s",
                        dto.getPostId(),
                        dto.getTitle(),
                        dto.getAuthorName(),
                        dto.getSimilarityScore(),
                        dto.getReason()))
                .collect(Collectors.joining(";"));
    }

    /**
     * 解析缓存的推荐结果
     */
    private List<RecommendPostDTO> parseCachedRecommendations(String cached, int limit) {
        List<RecommendPostDTO> result = new ArrayList<>();
        String[] items = cached.split(";");
        int count = 0;

        for (String item : items) {
            if (count >= limit) break;

            String[] parts = item.split("\\|");
            if (parts.length >= 5) {
                RecommendPostDTO dto = new RecommendPostDTO();
                dto.setPostId(parts[0]);
                dto.setTitle(parts[1]);
                dto.setAuthorName(parts[2]);
                dto.setSimilarityScore(Double.parseDouble(parts[3]));
                dto.setReason(parts[4]);
                result.add(dto);
                count++;
            }
        }

        return result;
    }

    /**
     * 内部类：带分数的文章
     */
    private static class ScoredPost {
        private final BlogPostEntity post;
        private final double similarity;
        private final List<String> matchedTags;

        public ScoredPost(BlogPostEntity post, double similarity, List<String> matchedTags) {
            this.post = post;
            this.similarity = similarity;
            this.matchedTags = matchedTags;
        }

        public BlogPostEntity getPost() {
            return post;
        }

        public double getSimilarity() {
            return similarity;
        }

        public List<String> getMatchedTags() {
            return matchedTags;
        }
    }
}
