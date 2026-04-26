package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.BlogPostCreateRequestDTO;
import com.sipanblog.sipanblogsystem.DTO.BlogPostQueryDTO;
import com.sipanblog.sipanblogsystem.DTO.BlogPostResponseDTO;
import com.sipanblog.sipanblogsystem.DTO.BlogPostUpdateRequestDTO;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogPostEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogTagEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogPostTagRelEntity;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.SysResourceEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogAccessLogEntity;
import com.sipanblog.sipanblogsystem.Enum.*;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogPostMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogTagMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogPostTagRelMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogAccessLogMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Service.SysResourceService;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 博客文章服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlogPostService {

    private final BlogPostMapper blogPostMapper;
    private final RealnameService realnameService;
    private final BlogTagMapper blogTagMapper;
    private final BlogPostTagRelMapper blogPostTagRelMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final NotificationService notificationService;
    private final BlogCommentMapper blogCommentMapper;
    private final BlogTagService blogTagService;
    private final com.sipanblog.sipanblogsystem.Service.UserService userService;
    private final SysResourceService sysResourceService;
    private final BlogAccessLogMapper blogAccessLogMapper;

    /**
     * 发布博客文章
     * @param userId 用户 ID
     * @param requestDTO 请求参数
     * @return 文章 ID
     */
    @Transactional(rollbackFor = Exception.class)
   public String publishBlog(String userId, BlogPostCreateRequestDTO requestDTO) {
        // 【核心业务规则】检查用户是否已实名认证
        realnameService.checkCanPublishBlog(userId);

        // 生成文章编号
        String postNo = generatePostNo();
        String postId = UuidUtil.generate();

        // 创建文章
        BlogPostEntity blogPost = new BlogPostEntity();
        blogPost.setId(postId);
        blogPost.setPostNo(postNo);
        blogPost.setUserId(userId);
        blogPost.setTitle(requestDTO.getTitle());
        blogPost.setContent(requestDTO.getContent());
        blogPost.setSummary(requestDTO.getSummary());
        blogPost.setCoverImage(requestDTO.getCoverImage());
        
        // 设置状态，默认为待审核
        Integer status = requestDTO.getStatus() != null ? requestDTO.getStatus() : PostStatusEnum.PENDING_AUDIT.getValue();
        blogPost.setStatus(PostStatusEnum.fromValue(status));
        
        blogPost.setViewCount(0L);
        blogPost.setLikeCount(0L);
        blogPost.setCommentCount(0L);
        blogPost.setIsTop(TopStatusEnum.NOT_TOP);
        
        // 设置是否允许评论
        Integer canComment = requestDTO.getCanComment() != null ? requestDTO.getCanComment() : 1;
        blogPost.setCanComment(CommentPermissionEnum.fromValue(canComment));
        
        // 如果是已发布状态，设置发布时间
        if (status == PostStatusEnum.PUBLISHED.getValue()) {
            blogPost.setPublishTime(LocalDateTime.now());
        }

        blogPostMapper.insert(blogPost);
        
        // 保存标签关联(支持通过标签 ID 或标签名)
        List<String> tagIds = new ArrayList<>();
        if (requestDTO.getTagIds() != null && !requestDTO.getTagIds().isEmpty()) {
            tagIds.addAll(requestDTO.getTagIds());
        }
        if (requestDTO.getTagNames() != null && !requestDTO.getTagNames().isEmpty()) {
            // 根据标签名自动创建或获取标签
            List<String> nameTagIds = blogTagService.getOrCreateTagIdsByNames(requestDTO.getTagNames());
            tagIds.addAll(nameTagIds);
        }
        if (!tagIds.isEmpty()) {
            savePostTags(postId, tagIds);
        }

        log.info("用户 {} 发布博客文章：{}, ID: {}", userId, requestDTO.getTitle(), postId);

        return postId;
    }

    /**
     * 编辑博客文章
     * @param userId 用户 ID
     * @param requestDTO 请求参数
     */
    @Transactional(rollbackFor = Exception.class)
  public void updateBlog(String userId, BlogPostUpdateRequestDTO requestDTO) {
        String postId = requestDTO.getPostId();
        
        // 【核心业务规则】检查用户是否已实名认证
       realnameService.checkCanPublishBlog(userId);

        // 查询文章
        BlogPostEntity existingBlog = blogPostMapper.selectById(postId);
        if (existingBlog == null) {
            throw new RuntimeException("文章不存在");
        }

        // 校验文章所有权
        if (!existingBlog.getUserId().equals(userId)) {
            // 检查是否为管理员
            SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
            if (user == null || user.getUserType() != UserTypeEnum.ADMIN) {
                throw new RuntimeException("无权限编辑该文章");
            }
        }

        // 更新文章信息
       if (StringUtils.hasText(requestDTO.getTitle())) {
           existingBlog.setTitle(requestDTO.getTitle());
       }
       if (StringUtils.hasText(requestDTO.getContent())) {
           existingBlog.setContent(requestDTO.getContent());
       }
       if (requestDTO.getSummary() != null) {
           existingBlog.setSummary(requestDTO.getSummary());
       }
       if (requestDTO.getCoverImage() != null) {
           existingBlog.setCoverImage(requestDTO.getCoverImage());
       }
       if (requestDTO.getStatus() != null) {
           PostStatusEnum newStatus = PostStatusEnum.fromValue(requestDTO.getStatus());
           existingBlog.setStatus(newStatus);
           // 如果从草稿或待审核变为已发布，设置发布时间
           if (newStatus == PostStatusEnum.PUBLISHED && existingBlog.getPublishTime() == null) {
               existingBlog.setPublishTime(LocalDateTime.now());
           }
       }
       if (requestDTO.getCanComment() != null) {
           existingBlog.setCanComment(CommentPermissionEnum.fromValue(requestDTO.getCanComment()));
       }
       
       existingBlog.setUpdateTime(LocalDateTime.now());

        blogPostMapper.updateById(existingBlog);
        
        // 更新标签关联（先删除旧的，再添加新的）
        if (requestDTO.getTagIds() != null || requestDTO.getTagNames() != null) {
            deletePostTags(postId);
            
            List<String> tagIds = new ArrayList<>();
            if (requestDTO.getTagIds() != null) {
                tagIds.addAll(requestDTO.getTagIds());
            }
            if (requestDTO.getTagNames() != null && !requestDTO.getTagNames().isEmpty()) {
                // 根据标签名自动创建或获取标签
                List<String> nameTagIds = blogTagService.getOrCreateTagIdsByNames(requestDTO.getTagNames());
                tagIds.addAll(nameTagIds);
            }
            
            if (!tagIds.isEmpty()) {
                savePostTags(postId, tagIds);
            }
        }

        log.info("用户 {} 更新博客文章：{}, ID: {}", userId, existingBlog.getTitle(), postId);
    }

    /**
     * 删除博客文章
     * @param userId 用户 ID
     * @param postId 文章 ID
     */
    @Transactional(rollbackFor = Exception.class)
  public void deleteBlog(String userId, String postId) {
        BlogPostEntity existingBlog = blogPostMapper.selectById(postId);
        if (existingBlog == null) {
            throw new RuntimeException("文章不存在");
        }

        // 校验文章所有权（管理员可以删除任何文章）
        if (!existingBlog.getUserId().equals(userId)) {
            // 检查是否为管理员
            SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
            if (user == null || user.getUserType() != UserTypeEnum.ADMIN) {
                throw new RuntimeException("无权限删除该文章");
            }
        }

        blogPostMapper.deleteById(postId);

        log.info("用户 {} 删除博客文章，ID: {}", userId, postId);
    }

    /**
     * 根据 ID 获取博客文章详情
     * @param postId 文章 ID
     * @return 文章详情
     */
  public BlogPostResponseDTO getBlogById(String postId) {
        BlogPostEntity blogPost = blogPostMapper.selectById(postId);
        if (blogPost == null) {
            throw new RuntimeException("文章不存在");
        }
        
        return convertToDTO(blogPost);
    }

    /**
     * 分页查询博客文章列表
     * @param queryDTO 查询参数
     * @return 分页结果
     */
    public Page<BlogPostResponseDTO> listBlogs(BlogPostQueryDTO queryDTO) {
        // 1. 构建 MyBatis-Plus 查询条件
        LambdaQueryWrapper<BlogPostEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 2. 标题关键词模糊查询（大小写不敏感）
        if (StringUtils.hasText(queryDTO.getTitleKeyword())) {
            // 将关键词转换为小写后进行模糊查询
            wrapper.like(BlogPostEntity::getTitle, queryDTO.getTitleKeyword().toLowerCase());
        }
        
        // 3. 按作者 ID 过滤
        if (StringUtils.hasText(queryDTO.getUserId())) {
            wrapper.eq(BlogPostEntity::getUserId, queryDTO.getUserId());
        }
        
        // 4. 按文章状态过滤
        if (queryDTO.getStatus() != null) {
            wrapper.eq(BlogPostEntity::getStatus, PostStatusEnum.fromValue(queryDTO.getStatus()));
        }
        
        // 5. 排除已删除的文章
        wrapper.eq(BlogPostEntity::getDeleted, 0);
        
        // 6. 排序处理
        String orderBy = queryDTO.getOrderBy();
        
        // 综合热度排序：使用自定义防刷算法
        if ("hot".equalsIgnoreCase(orderBy)) {
            // 热度计算模型包含：时间衰减、对数压缩、互动质量等多重因子
            // 由于 MyBatis-Plus 不支持复杂计算，采用内存排序方式
            // 6.1 先查询所有符合条件的数据
            List<BlogPostEntity> allRecords = blogPostMapper.selectList(wrapper);
            
            // 6.2 根据热度分数降序排序
            allRecords.sort((a, b) -> {
                double hotA = calculateHotScore(a);
                double hotB = calculateHotScore(b);
                return Double.compare(hotB, hotA); // 降序
            });
            
            // 6.3 手动分页处理
            int pageNum = queryDTO.getPageNum();
            int pageSize = queryDTO.getPageSize();
            int total = allRecords.size();
            int fromIndex = (pageNum - 1) * pageSize;
            int toIndex = Math.min(fromIndex + pageSize, total);
            
            List<BlogPostEntity> pageRecords = fromIndex < total ? 
                allRecords.subList(fromIndex, toIndex) : 
                new ArrayList<>();
            
            // 6.4 转换为 DTO 并返回分页结果
            List<BlogPostResponseDTO> dtoList = pageRecords.stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());
            
            Page<BlogPostResponseDTO> dtoPage = new Page<>(pageNum, pageSize, total);
            dtoPage.setRecords(dtoList);
            return dtoPage;
        } else {
            // 普通字段排序处理
            String orderByField = getOrderByField(orderBy);
            
            // 根据排序字段和顺序构建查询条件
            if ("createTime".equals(orderByField)) {
                if ("asc".equalsIgnoreCase(queryDTO.getOrder())) {
                    wrapper.orderByAsc(true, BlogPostEntity::getCreateTime);
                } else {
                    wrapper.orderByDesc(true, BlogPostEntity::getCreateTime);
                }
            } else if ("publishTime".equals(orderByField)) {
                if ("asc".equalsIgnoreCase(queryDTO.getOrder())) {
                    wrapper.orderByAsc(true, BlogPostEntity::getPublishTime);
                } else {
                    wrapper.orderByDesc(true, BlogPostEntity::getPublishTime);
                }
            } else if ("updateTime".equals(orderByField)) {
                if ("asc".equalsIgnoreCase(queryDTO.getOrder())) {
                    wrapper.orderByAsc(true, BlogPostEntity::getUpdateTime);
                } else {
                    wrapper.orderByDesc(true, BlogPostEntity::getUpdateTime);
                }
            } else if ("viewCount".equals(orderByField)) {
                if ("asc".equalsIgnoreCase(queryDTO.getOrder())) {
                    wrapper.orderByAsc(true, BlogPostEntity::getViewCount);
                } else {
                    wrapper.orderByDesc(true, BlogPostEntity::getViewCount);
                }
            } else if ("likeCount".equals(orderByField)) {
                if ("asc".equalsIgnoreCase(queryDTO.getOrder())) {
                    wrapper.orderByAsc(true, BlogPostEntity::getLikeCount);
                } else {
                    wrapper.orderByDesc(true, BlogPostEntity::getLikeCount);
                }
            } else if ("commentCount".equals(orderByField)) {
                if ("asc".equalsIgnoreCase(queryDTO.getOrder())) {
                    wrapper.orderByAsc(true, BlogPostEntity::getCommentCount);
                } else {
                    wrapper.orderByDesc(true, BlogPostEntity::getCommentCount);
                }
            } else {
                // 默认按创建时间降序排序
                wrapper.orderByDesc(true, BlogPostEntity::getCreateTime);
            }
            
            // 执行分页查询
            Page<BlogPostEntity> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
            Page<BlogPostEntity> resultPage = blogPostMapper.selectPage(page, wrapper);
            
            // 【修复】由于 MyBatis-Plus 3.5.x 在 Spring Boot 3 中分页插件不生效，手动查询 total
            long total = blogPostMapper.selectCount(wrapper);
            
            // 转换为 DTO 并返回分页结果
            List<BlogPostResponseDTO> dtoList = resultPage.getRecords().stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());
            
            Page<BlogPostResponseDTO> dtoPage = new Page<>(resultPage.getCurrent(), resultPage.getSize(), total);
            dtoPage.setRecords(dtoList);
            
            return dtoPage;
        }
    }

    /**
     * 获取用户的已发布博客列表
     * @param userId 用户 ID
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @return 分页结果
     */
  public Page<BlogPostResponseDTO> listUserPublishedBlogs(String userId, Integer pageNum, Integer pageSize) {
        BlogPostQueryDTO queryDTO = new BlogPostQueryDTO();
        queryDTO.setUserId(userId);
        queryDTO.setStatus(PostStatusEnum.PUBLISHED.getValue());
        queryDTO.setPageNum(pageNum);
        queryDTO.setPageSize(pageSize);
        queryDTO.setOrderBy("publish_time");
        queryDTO.setOrder("desc");
        
        return listBlogs(queryDTO);
    }

    /**
     * 增加文章浏览次数并记录访问日志
     * @param postId 文章 ID
     * @param userId 访问用户 ID（可选）
     * @param ipAddress 访问者 IP 地址
     */
    @Transactional(rollbackFor = Exception.class)
  public void incrementViewCount(String postId, String userId, String ipAddress) {
        // 1. 增加文章的浏览计数
        BlogPostEntity blogPost = blogPostMapper.selectById(postId);
        if (blogPost != null) {
            blogPost.setViewCount(blogPost.getViewCount() + 1);
            blogPostMapper.updateById(blogPost);
        }
        
        // 2. 记录访问日志
        try {
            BlogAccessLogEntity accessLog = new BlogAccessLogEntity();
            accessLog.setId(UuidUtil.generate());
            accessLog.setPostId(postId);
            accessLog.setUserId(userId); // 登录用户才有 userId，匿名为 null
            accessLog.setIpAddress(ipAddress);
            accessLog.setUserAgent(null); // 可选：如果需要可以添加
            blogAccessLogMapper.insert(accessLog);
        } catch (Exception e) {
            log.error("记录访问日志失败：postId={}, userId={}, error={}", postId, userId, e.getMessage());
            // 不影响主流程
        }
    }
    
    /**
     * 增加文章浏览次数（不记录访问日志的兼容方法）
     * @param postId 文章 ID
     */
    @Deprecated
    @Transactional(rollbackFor = Exception.class)
  public void incrementViewCount(String postId) {
        incrementViewCount(postId, null, "0:0:0:0:0:0:0:1");
    }

    /**
     * 生成文章编号
     * @return 文章编号
     */
   private String generatePostNo() {
        // 格式：POST_YYYYMMDDHHmmss_随机数
     return "POST_" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                .format(LocalDateTime.now()) + "_" + (int)(Math.random() * 1000);
    }

    /**
     * 保存文章与标签的关联关系
     * @param postId 文章 ID
     * @param tagIds 标签 ID 列表
     */
   private void savePostTags(String postId, List<String> tagIds) {
        for (String tagId : tagIds) {
            BlogPostTagRelEntity rel = new BlogPostTagRelEntity();
            rel.setId(UuidUtil.generate());
            rel.setPostId(postId);
            rel.setTagId(tagId);
            blogPostTagRelMapper.insert(rel);
        }
    }

    /**
     * 删除文章的标签关联
     * @param postId 文章 ID
     */
   private void deletePostTags(String postId) {
        LambdaQueryWrapper<BlogPostTagRelEntity> wrapper= new LambdaQueryWrapper<>();
        wrapper.eq(BlogPostTagRelEntity::getPostId, postId);
        blogPostTagRelMapper.delete(wrapper);
    }

    /**
     * 将实体转换为 DTO
     * @param blogPost 文章实体
     * @return 文章 DTO
     */
   private BlogPostResponseDTO convertToDTO(BlogPostEntity blogPost) {
        BlogPostResponseDTO dto = new BlogPostResponseDTO();
        dto.setId(blogPost.getId());
        dto.setPostNo(blogPost.getPostNo());
        dto.setUserId(blogPost.getUserId());
        dto.setTitle(blogPost.getTitle());
        dto.setSummary(blogPost.getSummary());
        dto.setContent(blogPost.getContent());
        dto.setCoverImage(blogPost.getCoverImage());
        dto.setViewCount(blogPost.getViewCount());
        dto.setLikeCount(blogPost.getLikeCount());
        
        // 【关键修改】动态统计未被软删除的评论数量
        Long commentCount = getActualCommentCount(blogPost.getId());
        dto.setCommentCount(commentCount);
        
        dto.setStatus(blogPost.getStatus().getValue());
        dto.setIsTop(blogPost.getIsTop().getValue());
        dto.setCanComment(blogPost.getCanComment().getValue());
        dto.setCreateTime(blogPost.getCreateTime());
        dto.setUpdateTime(blogPost.getUpdateTime());
        dto.setPublishTime(blogPost.getPublishTime());
        
        // 获取作者名称和头像
        SysAuthIndexEntity auth = sysAuthIndexMapper.selectById(blogPost.getUserId());
        if (auth != null) {
            dto.setAuthorName(auth.getUsername());
            
            // 【核心】所有用户类型都从 sys_auth_index 获取头像
            String avatar = auth.getAvatar();
            
            // 如果有头像，构建完整的 URL 后添加到 DTO 中
            if (avatar != null && !avatar.trim().isEmpty()) {
                dto.setAuthorAvatar(buildAvatarUrl(avatar));
            }
        }
        
        // 获取标签列表
        List<BlogPostTagRelEntity> tagRels = getPostTagRels(blogPost.getId());
        if (!tagRels.isEmpty()) {
            List<String> tagIds = tagRels.stream()
                    .map(BlogPostTagRelEntity::getTagId)
                    .collect(Collectors.toList());
            
            List<BlogTagEntity> tags = blogTagMapper.selectBatchIds(tagIds);
            List<BlogPostResponseDTO.TagInfoDTO> tagInfoList = tags.stream()
                    .map(tag -> {
                        BlogPostResponseDTO.TagInfoDTO tagInfo = new BlogPostResponseDTO.TagInfoDTO();
                        tagInfo.setId(tag.getId());
                        tagInfo.setTagName(tag.getTagName());
                        tagInfo.setTagCode(tag.getTagCode());
                        return tagInfo;
                    })
                    .collect(Collectors.toList());
            
            dto.setTags(tagInfoList);
        }
        
        // 【新增】计算并设置热度分数
        dto.setHotScore(calculateHotScore(blogPost));
        
        return dto;
    }

    /**
     * 获取文章的实际评论数量（未被软删除且已通过审核的评论）
     * @param postId 文章 ID
     * @return 评论数量
     */
    /**
     * 获取文章的实际评论数量（统计未被软删除且非 HIDDEN 状态的评论）
     * @param postId 文章 ID
     * @return 评论数量
     */
   private Long getActualCommentCount(String postId) {
        LambdaQueryWrapper<BlogCommentEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogCommentEntity::getPostId, postId)
               .eq(BlogCommentEntity::getDeleted, 0)  // 只统计未被软删除的评论
               .ne(BlogCommentEntity::getStatus, CommentStatusEnum.HIDDEN);  // 统计所有非 HIDDEN 状态的评论（包括 PENDING 和 SHOW）
        return blogCommentMapper.selectCount(wrapper);
    }

    /**
     * 获取文章的标签关联
     * @param postId 文章 ID
     * @return 标签关联列表
     */
   private List<BlogPostTagRelEntity> getPostTagRels(String postId) {
        LambdaQueryWrapper<BlogPostTagRelEntity> wrapper= new LambdaQueryWrapper<>();
        wrapper.eq(BlogPostTagRelEntity::getPostId, postId);
        return blogPostTagRelMapper.selectList(wrapper);
    }

    /**
     * 管理员审核文章
     * @param postId 文章 ID
     * @param auditStatus 审核状态 0-草稿，1-待审核，2-已发布，3-已拒绝，4-下架
     * @param reason 审核原因
     */
    @Transactional(rollbackFor = Exception.class)
  public void adminAuditBlog(String postId, Integer auditStatus, String reason) {
        BlogPostEntity blogPost = blogPostMapper.selectById(postId);
        if (blogPost == null) {
            throw new RuntimeException("文章不存在");
        }

        // 更新审核状态
        PostStatusEnum oldStatus = blogPost.getStatus();
        blogPost.setStatus(PostStatusEnum.fromValue(auditStatus));
        blogPost.setUpdateTime(LocalDateTime.now());
        
        // 如果审核通过，设置发布时间
        if (auditStatus == PostStatusEnum.PUBLISHED.getValue() && blogPost.getPublishTime() == null) {
            blogPost.setPublishTime(LocalDateTime.now());
        }
        
        blogPostMapper.updateById(blogPost);

        // 发送审核结果通知给用户
        try {
            sendAuditNotificationToUser(blogPost.getUserId(), postId, blogPost.getTitle(), auditStatus, reason);
        } catch (Exception e) {
            log.error("发送审核通知失败", e);
        }

        log.info("管理员审核文章：{}, 状态：{}, 原因：{}", postId, auditStatus, reason);
    }

    /**
     * 发送审核结果通知给用户
     * @param userId 用户 ID
     * @param postId 文章 ID
     * @param title 文章标题
     * @param auditStatus 审核状态
     * @param reason 审核原因
     */
    private void sendAuditNotificationToUser(String userId, String postId, String title, Integer auditStatus, String reason) {
        String notificationTitle;
        String notificationContent;
        
        if (auditStatus == PostStatusEnum.PUBLISHED.getValue()) {
            notificationTitle = "文章审核通过";
            notificationContent = String.format("您的文章《%s》已通过审核，现已发布。", title);
        } else if (auditStatus == PostStatusEnum.REJECTED.getValue()) {
            notificationTitle = "文章审核未通过";
            notificationContent = String.format("您的文章《%s》未通过审核，原因：%s", title, reason != null ? reason : "内容不符合规范");
        } else {
            return; // 其他状态不需要发送通知
        }
        
        notificationService.sendAuditNotification(
            userId,
            notificationTitle,
            notificationContent,
            "blog_post_audit",
            postId
        );
        
        log.info("已向用户 {} 发送文章审核通知：{}", userId, notificationTitle);
    }

    /**
     * 批量审核文章
     * @param postIds 文章 ID 列表
     * @param auditStatus 审核状态（2-通过，3-拒绝）
     * @param reason 拒绝原因（仅当审核状态为 3 时需要）
     * @return 审核结果统计信息
     */
  public Map<String, Object> batchAuditBlogs(java.util.List<String> postIds, Integer auditStatus, String reason) {
        int successCount = 0;
        int failCount = 0;
        List<String> failedIds = new ArrayList<>();
        
        for (String postId : postIds) {
            try {
                adminAuditBlog(postId, auditStatus, reason != null ? reason : "");
                successCount++;
            } catch (Exception e) {
                failCount++;
                failedIds.add(postId);
                log.error("批量审核文章失败：{}", postId, e);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", successCount);
        result.put("failed", failCount);
        result.put("total", postIds.size());
        result.put("failedIds", failedIds);
        
        return result;
    }

    
    
    /**
     * 获取排序字段名
     * @param orderBy 排序字段
     * @return 对应的实体字段
     */
   private String getOrderByField(String orderBy) {
        switch (orderBy) {
            case "view_count":
                return "viewCount";
            case "like_count":
                return "likeCount";
            case "comment_count":
                return "commentCount";
            case "publish_time":
                return "publishTime";
            case "update_time":
                return "updateTime";
            default:
                return "createTime";
        }
    }
    
    /**
     * 计算文章热度分数
     * 【防刷算法】多维度综合计算，包含时间衰减、对数压缩等机制
     * 
     * 核心公式：
     * 基础分 = log(阅读数 + 1) × 40% + log(点赞数 + 1) × 35% + log(评论数 + 1) × 25%
     * 时间衰减因子 = e^(-天数/30)  [30 天半衰期]
     * 互动质量系数 = min(1.5, (点赞数/评论数) 的合理比值)
     * 最终热度 = 基础分 × 时间衰减 × 互动质量 × 新鲜度加成
     * 
     * @param post 文章实体
     * @return 热度分数
     */
    private double calculateHotScore(BlogPostEntity post) {
        long viewCount = post.getViewCount() != null ? post.getViewCount() : 0;
        long likeCount = post.getLikeCount() != null ? post.getLikeCount() : 0;
        long commentCount = post.getCommentCount() != null ? post.getCommentCount() : 0;
        
        // 【防刷机制 1】使用对数压缩，避免单一指标过高
        // log(x+1) 增长缓慢，可以有效防止通过刷量获得过高的分数
        double logViews = Math.log(viewCount + 1);
        double logLikes = Math.log(likeCount + 1);
        double logComments = Math.log(commentCount + 1);
        
        // 权重分配（与原来保持一致，但使用对数后的值）
        double baseScore = logViews * 0.4 + logLikes * 0.35 + logComments * 0.25;
        
        // 【防刷机制 2】时间衰减因子 - 新文章有加成，老文章逐渐衰减
        // 使用 30 天作为半衰期，即 30 天后热度减半
        double timeDecay = calculateTimeDecay(post.getPublishTime());
        
        // 【防刷机制 3】互动质量系数 - 防止只刷阅读不互动
        // 合理的赞评比在 0.5-2.0 之间，过高或过低都会降低质量系数
        double interactionQuality = calculateInteractionQuality(likeCount, commentCount);
        
        // 【防刷机制 4】新鲜度加成 - 7 天内的文章有额外加成
        double freshnessBonus = calculateFreshnessBonus(post.getPublishTime());
        
        // 最终热度 = 基础分 × 时间衰减 × 互动质量 × 新鲜度加成
        double finalScore = baseScore * timeDecay * interactionQuality * freshnessBonus;
        
        // 放大 100 倍以便前端显示（保持与之前相似的数值范围）
        return finalScore * 100;
    }
    
    /**
     * 计算时间衰减因子
     * 使用指数衰减模型：e^(-days/30)
     * 30 天半衰期，90 天后衰减到约 5%
     * @param publishTime 发布时间
     * @return 衰减因子 (0-1.5]
     */
    private double calculateTimeDecay(LocalDateTime publishTime) {
        if (publishTime == null) {
            return 1.0;
        }
        
        long daysSincePublish = java.time.Duration.between(publishTime, LocalDateTime.now()).toDays();
        
        // 指数衰减：e^(-days/30)
        // 新文章 (0 天): 1.0
        // 7 天：0.79
        // 30 天：0.37 (半衰期)
        // 90 天：0.05
        double decay = Math.exp(-daysSincePublish / 30.0);
        
        // 设置最小值，避免老文章完全失去曝光
        return Math.max(decay, 0.1);
    }
    
    /**
     * 计算互动质量系数
     * 通过分析点赞和评论的比例，识别异常刷量行为
     * @param likeCount 点赞数
     * @param commentCount 评论数
     * @return 质量系数 [0.5-1.5]
     */
    private double calculateInteractionQuality(long likeCount, long commentCount) {
        // 如果没有任何互动，返回基础值
        if (likeCount == 0 && commentCount == 0) {
            return 1.0;
        }
        
        // 计算赞评比
        double ratio = commentCount == 0 ? likeCount : (double) likeCount / commentCount;
        
        // 理想比例：1:1 到 3:1 之间（即 ratio 在 1-3 之间）
        // 正常博客的赞评比通常在 2:1 左右
        
        if (ratio < 1) {
            // 评论比点赞多，可能是高质量讨论，给予奖励
            return 1.2;
        } else if (ratio <= 3) {
            // 理想区间，正常互动
            return 1.0;
        } else if (ratio <= 10) {
            // 点赞远多于评论，轻微惩罚（可能是刷赞）
            return 0.8;
        } else {
            // 极端情况：只有点赞几乎没有评论，严重惩罚（疑似刷量）
            return 0.5;
        }
    }
    
    /**
     * 计算新鲜度加成
     * 7 天内的文章获得额外加成，鼓励新内容
     * @param publishTime 发布时间
     * @return 新鲜度系数 [1.0-1.3]
     */
    private double calculateFreshnessBonus(LocalDateTime publishTime) {
        if (publishTime == null) {
            return 1.0;
        }
        
        long daysSincePublish = java.time.Duration.between(publishTime, LocalDateTime.now()).toDays();
        
        if (daysSincePublish <= 1) {
            // 24 小时内：30% 加成
            return 1.3;
        } else if (daysSincePublish <= 3) {
            // 3 天内：20% 加成
            return 1.2;
        } else if (daysSincePublish <= 7) {
            // 7 天内：10% 加成
            return 1.1;
        } else {
            // 超过 7 天：无加成
            return 1.0;
        }
    }

    /**
     * 构建头像完整的 URL
     * @param avatar 数据库中的头像路径
     * @return 完整的头像 URL
     */
    private String buildAvatarUrl(String avatar) {
        // 如果已经是完整 URL，直接返回
        if (avatar != null && (avatar.startsWith("http://") || avatar.startsWith("https://"))) {
            return avatar;
        }
        
        // 检查是否已经包含 /files/ 前缀
        if (avatar != null && avatar.startsWith("/files/")) {
            return avatar;
        }
        
        // 添加 /files/ 前缀
        return "/files/" + (avatar.startsWith("/") ? avatar.substring(1) : avatar);
    }
}
