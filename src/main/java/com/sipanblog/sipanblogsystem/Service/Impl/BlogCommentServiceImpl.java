package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.BlogCommentEntity;
import com.sipanblog.sipanblogsystem.Entity.BlogPostEntity;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Enum.CommentStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.BlogCommentMapper;
import com.sipanblog.sipanblogsystem.Mapper.BlogPostMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Service.NotificationService;
import com.sipanblog.sipanblogsystem.Service.UserService;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 博客评论服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlogCommentServiceImpl implements com.sipanblog.sipanblogsystem.Service.BlogCommentService {

    private final BlogCommentMapper blogCommentMapper;
    private final NotificationService notificationService;
    private final UserService userService;
    private final BlogPostMapper blogPostMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;

    @Override
    public Page<BlogCommentEntity> listComments(Integer pageNum, Integer pageSize, String content, Integer status, String postId, String parentId) {
        // 构建查询条件
        LambdaQueryWrapper<BlogCommentEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 评论内容模糊查询
        if (StringUtils.hasText(content)) {
            wrapper.like(BlogCommentEntity::getContent, content);
        }
        
        // 【关键修改】按状态查询（仅当 status 参数不为 null 时才过滤）
        // 前端不再传递 status 参数，后端会查询所有状态的评论，然后在构建树形结构时过滤
        if (status != null) {
            wrapper.eq(BlogCommentEntity::getStatus, getStatusEnum(status));
        }
        
        // 按文章 ID 查询
        if (StringUtils.hasText(postId)) {
            wrapper.eq(BlogCommentEntity::getPostId, postId);
        }
        
        // 【关键修改】查询所有评论（包括回复评论）
        // 如果有 parentId，查询该父评论下的子评论
        if (StringUtils.hasText(parentId)) {
            wrapper.eq(BlogCommentEntity::getParentId, parentId);
        }
        // 如果没有 parentId，查询所有评论（不再限制只查顶级评论）
        
        // 只查询未删除的评论
        wrapper.eq(BlogCommentEntity::getDeleted, 0);
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(BlogCommentEntity::getCreateTime);
        
        // 分页查询
        Page<BlogCommentEntity> page = new Page<>(pageNum, pageSize);
        return blogCommentMapper.selectPage(page, wrapper);
    }

    /**
     * 分页查询评论列表（包含用户信息和文章信息）
     */
    public Map<String, Object> listCommentsWithUserInfo(Integer pageNum, Integer pageSize, String content, Integer status, String postId, String parentId) {
        // 先查询评论列表
        Page<BlogCommentEntity> commentPage = listComments(pageNum, pageSize, content, status, postId, parentId);
        
        // 【修复】手动查询总记录数（解决分页拦截器未配置导致 total=0 的问题）
        long totalCount = countComments(content, status, postId, parentId);
        
        // 转换为包含用户信息和文章信息的 Map 列表
        List<Map<String, Object>> commentList = commentPage.getRecords().stream()
                .map(this::commentToMap)
                .collect(Collectors.toList());
        
        // 【关键修改】构建评论树形结构，将子评论嵌套到父评论中
        Map<String, Object> result = buildCommentTreeResult(commentList, totalCount, commentPage.getSize(), commentPage.getCurrent());
        
        return result;
    }

    /**
     * 查询所有评论（平铺结构，用于后端管理页面）
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param content 评论内容关键词
     * @param status 审核状态（null 表示不过滤）
     * @param postId 文章 ID
     * @return 包含评论列表和分页信息的 Map
     */
    public Map<String, Object> listAllCommentsFlat(Integer pageNum, Integer pageSize, String content, Integer status, String postId) {
        // 查询评论列表（不过滤状态，返回所有评论）
        LambdaQueryWrapper<BlogCommentEntity> wrapper = new LambdaQueryWrapper<>();
        
        if (StringUtils.hasText(content)) {
            wrapper.like(BlogCommentEntity::getContent, content);
        }
        
        if (status != null) {
            wrapper.eq(BlogCommentEntity::getStatus, getStatusEnum(status));
        }
        
        if (StringUtils.hasText(postId)) {
            wrapper.eq(BlogCommentEntity::getPostId, postId);
        }
        
        wrapper.eq(BlogCommentEntity::getDeleted, 0);
        wrapper.orderByDesc(BlogCommentEntity::getCreateTime);
        
        Page<BlogCommentEntity> page = new Page<>(pageNum, pageSize);
        Page<BlogCommentEntity> resultPage = blogCommentMapper.selectPage(page, wrapper);
        
        // 转换为包含用户信息和文章信息的 Map 列表
        List<Map<String, Object>> commentList = resultPage.getRecords().stream()
                .map(this::commentToMap)
                .collect(Collectors.toList());
        
        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("records", commentList);
        result.put("total", resultPage.getTotal());
        result.put("size", resultPage.getSize());
        result.put("current", resultPage.getCurrent());
        
        return result;
    }

    /**
     * 构建评论树形结构结果
     * @param commentList 平铺的评论列表
     * @param totalCount 总数
     * @param size 每页大小
     * @param current 当前页码
     * @return 包含树形评论结构的 Map
     */
    private Map<String, Object> buildCommentTreeResult(List<Map<String, Object>> commentList, long totalCount, long size, long current) {
        // 创建评论映射表，key 为评论 ID，value 为评论节点（包含 replies 数组）
        Map<String, Map<String, Object>> commentMap = new HashMap<>();
        List<Map<String, Object>> rootComments = new ArrayList<>();
        
        // 第一步：初始化所有评论节点，添加 replies 字段
        for (Map<String, Object> comment : commentList) {
            Map<String, Object> node = new HashMap<>(comment);
            node.put("replies", new ArrayList<>());
            commentMap.put((String) comment.get("id"), node);
        }
        
        // 第二步：构建父子关系
        for (Map<String, Object> comment : commentList) {
            String id = (String) comment.get("id");
            Integer status = (Integer) comment.get("status");
            String parentId = (String) comment.get("parentId");
            
            if (parentId != null && !parentId.isEmpty() && commentMap.containsKey(parentId)) {
                // 有父评论，添加到父评论的 replies 中（子评论不进行状态过滤，全部展示）
                ((List<Map<String, Object>>) commentMap.get(parentId).get("replies")).add(commentMap.get(id));
            } else {
                // 没有父评论（顶级评论），只显示非 HIDDEN 状态的评论
                // 注意：PENDING(0) 和 SHOW(1) 都会展示，只有 HIDDEN(2) 才会被隐藏
                // 这样设计可以实现：
                // 1. 新发表的评论（PENDING）可以立即展示
                // 2. 审核通过的评论（SHOW）继续展示
                // 3. 审核拒绝的评论（HIDDEN）被隐藏
                if (status != null && status != CommentStatusEnum.HIDDEN.getValue()) {
                    rootComments.add(commentMap.get(id));
                }
            }
        }
        
        // 第三步：对顶级评论按时间排序（最新的在前）
        rootComments.sort((a, b) -> {
            java.time.LocalDateTime timeA = (java.time.LocalDateTime) a.get("createTime");
            java.time.LocalDateTime timeB = (java.time.LocalDateTime) b.get("createTime");
            return timeB.compareTo(timeA); // 倒序排列 - 最新的在前
        });
        
        // 第四步：对每个顶级评论的子评论按时间排序（最新的在前）
        for (Map<String, Object> rootComment : rootComments) {
            List<Map<String, Object>> replies = (List<Map<String, Object>>) rootComment.get("replies");
            if (!replies.isEmpty()) {
                replies.sort((a, b) -> {
                    java.time.LocalDateTime timeA = (java.time.LocalDateTime) a.get("createTime");
                    java.time.LocalDateTime timeB = (java.time.LocalDateTime) b.get("createTime");
                    return timeB.compareTo(timeA); // 倒序排列 - 最新的在前
                });
            }
        }
        
        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("records", rootComments);  // 只返回顶级评论（子评论已嵌套在 replies 中）
        result.put("total", totalCount);
        result.put("size", size);
        result.put("current", current);
        
        return result;
    }

    /**
     * 统计符合条件的评论数量
     */
    private long countComments(String content, Integer status, String postId, String parentId) {
        LambdaQueryWrapper<BlogCommentEntity> wrapper = new LambdaQueryWrapper<>();
        
        if (StringUtils.hasText(content)) {
            wrapper.like(BlogCommentEntity::getContent, content);
        }
        // 【关键修改】按状态查询（仅当 status 参数不为 null 时才过滤）
        if (status != null) {
            wrapper.eq(BlogCommentEntity::getStatus, getStatusEnum(status));
        }
        if (StringUtils.hasText(postId)) {
            wrapper.eq(BlogCommentEntity::getPostId, postId);
        }
        if (StringUtils.hasText(parentId)) {
            wrapper.eq(BlogCommentEntity::getParentId, parentId);
        }
        wrapper.eq(BlogCommentEntity::getDeleted, 0);
        
        return blogCommentMapper.selectCount(wrapper);
    }

    /**
     * 将评论实体转换为 Map（包含用户名和文章标题）
     */
    private Map<String, Object> commentToMap(BlogCommentEntity comment) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", comment.getId());
        map.put("commentNo", comment.getCommentNo());
        map.put("postId", comment.getPostId());
        map.put("userId", comment.getUserId());
        map.put("parentId", comment.getParentId());
        map.put("replyUserId", comment.getReplyUserId());
        map.put("content", comment.getContent());
        map.put("likeCount", comment.getLikeCount());
        map.put("status", comment.getStatus() != null ? comment.getStatus().getValue() : null);
        map.put("createTime", comment.getCreateTime());
        map.put("updateTime", comment.getUpdateTime());
        
        // 获取用户信息
        try {
            SysAuthIndexEntity user = sysAuthIndexMapper.selectById(comment.getUserId());
            if (user != null) {
                map.put("username", user.getUsername());
                map.put("authorName", user.getUsername());
                
                // 根据用户类型获取昵称和头像
                Integer userType = user.getUserType() != null ? user.getUserType().getValue() : null;
                String nickname = null;
                
                if (userType != null) {
                    if (userType == 3) { // 管理员
                        com.sipanblog.sipanblogsystem.Entity.UsrAdminEntity admin = 
                            userService.getAdminDetail(user.getBizUserId());
                        if (admin != null) {
                            nickname = admin.getAdminName();
                        }
                    } else if (userType == 2) { // 实名用户
                        com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity realname = 
                            userService.getRealnameDetail(user.getBizUserId());
                        if (realname != null) {
                            nickname = realname.getNickname();
                        }
                    } else { // 注册用户
                        com.sipanblog.sipanblogsystem.Entity.UsrRegisterEntity register = 
                            userService.getRegisterDetail(user.getBizUserId());
                        if (register != null) {
                            nickname = register.getNickname();
                        }
                    }
                }
                
                // 【核心】所有用户类型都从 sys_auth_index 获取头像
                String avatar = user.getAvatar();
                
                // 如果有昵称，添加到 map 中
                if (nickname != null && !nickname.trim().isEmpty()) {
                    map.put("nickname", nickname);
                }
                // 如果有头像，直接添加到 map 中（数据库中已存储完整路径）
                if (avatar != null && !avatar.trim().isEmpty()) {
                    map.put("avatar", avatar);
                }
            } else {
                map.put("username", "匿名用户");
                map.put("authorName", "匿名用户");
            }
        } catch (Exception e) {
            log.warn("获取用户信息失败：{}", comment.getUserId(), e);
            map.put("username", "匿名用户");
            map.put("authorName", "匿名用户");
        }
        
        // 获取文章标题
        try {
            BlogPostEntity post = blogPostMapper.selectById(comment.getPostId());
            if (post != null) {
                map.put("articleTitle", post.getTitle());
            } else {
                map.put("articleTitle", "文章已删除");
            }
        } catch (Exception e) {
            log.warn("获取文章信息失败：{}", comment.getPostId(), e);
            map.put("articleTitle", "未知文章");
        }
        
        return map;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminAuditComment(String commentId, Integer auditStatus, String reason) {
        BlogCommentEntity comment = blogCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }

        // 更新审核状态
        comment.setStatus(getStatusEnum(auditStatus));
        comment.setUpdateTime(LocalDateTime.now());
        
        blogCommentMapper.updateById(comment);

        log.info("管理员审核评论：{}, 状态：{}, 原因：{}", commentId, auditStatus, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(String commentId) {
        BlogCommentEntity comment = blogCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }

        // 获取当前登录用户 ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("用户未登录");
        }
        
        User principal = (User) authentication.getPrincipal();
        String currentUserId = principal.getPassword();
        
        // 检查是否是评论所有者
        if (!comment.getUserId().equals(currentUserId)) {
            throw new RuntimeException("只能删除自己的评论");
        }

        // 保存 postId 用于后续更新文章评论数
        String postId = comment.getPostId();
        
        // 递归删除所有子评论（子评论删除时不重复更新文章的评论数）
        deleteChildComments(commentId, false);

        // 逻辑删除当前评论
        blogCommentMapper.deleteById(commentId);
        
        // 【关键修改】减少文章的评论数量（只计算主评论的删除）
        BlogPostEntity post = blogPostMapper.selectById(postId);
        if (post != null) {
            post.setCommentCount(Math.max(0, post.getCommentCount() - 1));
            blogPostMapper.updateById(post);
        }

        log.info("用户 {} 删除评论：{}, 文章 ID: {}, 已更新文章评论数", currentUserId, commentId, postId);
    }

    /**
     * 递归删除所有子评论
     * @param parentId 父评论 ID
     * @param updateCommentCount 是否更新文章评论数（false 表示不更新，避免重复计算）
     */
    private void deleteChildComments(String parentId, boolean updateCommentCount) {
        LambdaQueryWrapper<BlogCommentEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogCommentEntity::getParentId, parentId);
        wrapper.eq(BlogCommentEntity::getDeleted, 0);
        
        List<BlogCommentEntity> childComments = blogCommentMapper.selectList(wrapper);
        
        for (BlogCommentEntity childComment : childComments) {
            // 递归删除子评论的子评论
            deleteChildComments(childComment.getId(), false);
            // 删除子评论
            blogCommentMapper.deleteById(childComment.getId());
            
            // 如果需要更新文章评论数（只在特定场景下使用）
            if (updateCommentCount) {
                BlogPostEntity post = blogPostMapper.selectById(childComment.getPostId());
                if (post != null) {
                    post.setCommentCount(Math.max(0, post.getCommentCount() - 1));
                    blogPostMapper.updateById(post);
                }
            }
        }
    }
    
    /**
     * 递归删除所有子评论（重载方法，默认不更新评论数）
     */
    private void deleteChildComments(String parentId) {
        deleteChildComments(parentId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reportComment(String commentId, String reason) {
        BlogCommentEntity comment = blogCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }

        // 获取当前登录用户 ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String reporterId;
        if (authentication == null || !authentication.isAuthenticated()) {
            reporterId = "anonymous";
        } else {
            // 从 principal 的 password 字段获取 userId（JWT Filter 中将 userId 存储在 password 字段）
            User principal = (User) authentication.getPrincipal();
            reporterId = principal.getPassword();
        }
        
        // 委托给 BlogCommentReportService 处理举报逻辑
        // 注意：此方法已被标记为 deprecated，应直接使用 BlogCommentReportService.reportComment()
        log.warn("调用了已废弃的 BlogCommentService.reportComment() 方法，建议使用 BlogCommentReportService.reportComment()");
        
        // 发送通知给所有管理员
        try {
            notifyAdmins(reporterId, commentId, comment.getContent(), reason);
        } catch (Exception e) {
            log.error("发送举报通知失败", e);
        }

        log.info("用户 {} 举报评论：{}, 原因：{}", reporterId, commentId, reason);
    }

    /**
     * 通知所有管理员有评论被举报
     */
    private void notifyAdmins(String reporterId, String commentId, String commentContent, String reason) {
        // 获取所有管理员 ID
        java.util.List<String> adminIds = userService.getAllAdminUserIds();
        
        for (String adminId : adminIds) {
            notificationService.sendSystemNotification(
                adminId,
                "评论举报通知",
                String.format("用户 %s 举报了一条评论：\"%s\"，原因：%s", 
                    reporterId, commentContent, reason != null ? reason : "未说明")
            );
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replyComment(String parentId, String content) {
        BlogCommentEntity parentComment = blogCommentMapper.selectById(parentId);
        if (parentComment == null) {
            throw new RuntimeException("父评论不存在");
        }

        // 获取当前登录用户 ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("用户未登录");
        }
        
        // 从 principal 的 password 字段获取 userId（JWT Filter 中将 userId 存储在 password 字段）
        User principal = (User) authentication.getPrincipal();
        String userId = principal.getPassword();

        // 生成评论编号
        String commentNo = generateCommentNo();
        
        // 创建回复评论
        BlogCommentEntity reply = new BlogCommentEntity();
        reply.setId(UuidUtil.generate());
        reply.setCommentNo(commentNo);
        reply.setPostId(parentComment.getPostId());
        reply.setParentId(parentId);
        reply.setUserId(userId);  // 设置回复者的用户 ID
        reply.setReplyUserId(parentComment.getUserId());
        reply.setContent(content);
        reply.setStatus(CommentStatusEnum.PENDING); // 回复评论也默认为待审核状态
        reply.setLikeCount(0L);
        reply.setDeleted(0);
        
        blogCommentMapper.insert(reply);
        
        // 【关键修改】增加文章的评论数量
        BlogPostEntity post = blogPostMapper.selectById(parentComment.getPostId());
        if (post != null) {
            post.setCommentCount(post.getCommentCount() + 1);
            blogPostMapper.updateById(post);
        }

        log.info("用户 {} 回复评论：{}, 内容：{}, 评论编号：{}", userId, parentId, content, commentNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createComment(String postId, String content, String parentId, String replyUserId) {
        // 获取当前登录用户 ID
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("用户未登录");
        }
        
        // 从 principal 的 password 字段获取 userId（JWT Filter 中将 userId 存储在 password 字段）
        User principal = (User) authentication.getPrincipal();
        String userId = principal.getPassword();
        
        // 生成评论编号
        String commentNo = generateCommentNo();
        
        // 创建评论
        BlogCommentEntity comment = new BlogCommentEntity();
        comment.setId(UuidUtil.generate());
        comment.setCommentNo(commentNo);
        comment.setPostId(postId);
        comment.setUserId(userId);  // 存储用户全局唯一 ID
        comment.setParentId(parentId);
        comment.setReplyUserId(replyUserId);
        comment.setContent(content);
        comment.setStatus(CommentStatusEnum.PENDING); // 新评论默认为待审核状态，需要管理员审核通过后才能显示
        comment.setLikeCount(0L);
        comment.setDeleted(0);
        
        blogCommentMapper.insert(comment);
        
        // 【关键修改】增加文章的评论数量
        BlogPostEntity post = blogPostMapper.selectById(postId);
        if (post != null) {
            post.setCommentCount(post.getCommentCount() + 1);
            blogPostMapper.updateById(post);
        }
        
        log.info("用户 {} 发表评论：{}, 文章 ID: {}, 评论编号：{}", userId, content, postId, commentNo);
    }

    /**
     * 生成评论编号
     * @return 评论编号
     */
    private String generateCommentNo() {
        // 格式：COMMENT_YYYYMMDDHHmmss_随机数
        return "COMMENT_" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                .format(java.time.LocalDateTime.now()) + "_" + (int)(Math.random() * 1000);
    }

    /**
     * 根据整数值获取枚举对象
     * @param value 整数值
     * @return 评论状态枚举
     */
    private CommentStatusEnum getStatusEnum(Integer value) {
        for (CommentStatusEnum status : CommentStatusEnum.values()) {
            if (status.getValue().equals(value)) {
                return status;
            }
        }
        // 默认返回审核中
        return CommentStatusEnum.PENDING;
    }
}
