package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.SysNotificationEntity;
import com.sipanblog.sipanblogsystem.Enum.NotificationTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysNotificationMapper;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统一通知服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final SysNotificationMapper sysNotificationMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;

    /**
     * 发送系统通知
     * @param userId 接收用户 ID
     * @param title 标题
     * @param content 内容
     */
  public void sendSystemNotification(String userId, String title, String content) {
      sendNotification(NotificationTypeEnum.SYSTEM, userId, null, title, content, null, null, null);
    }

    /**
     * 发送审核通知
     * @param userId 接收用户 ID
     * @param title 标题
     * @param content 内容
     * @param bizType 业务类型
     * @param bizId 业务 ID
     */
  public void sendAuditNotification(String userId, String title, String content, 
                                     String bizType, String bizId) {
      sendNotification(NotificationTypeEnum.AUDIT, userId, null, title, content, bizType, bizId, null);
    }

    /**
     * 发送私信
     * @param fromUserId 发送用户 ID
     * @param toUserId 接收用户 ID
     * @param title 标题
     * @param content 内容
     */
  public void sendPrivateMessage(String fromUserId, String toUserId, String title, String content) {
      sendNotification(NotificationTypeEnum.PRIVATE_MESSAGE, toUserId, fromUserId, title, content, null, null, null);
    }

    /**
     * 发送评论通知
     * @param userId 接收用户 ID
     * @param commentContent 评论内容
     * @param bizType 业务类型 (如：blog_post)
     * @param bizId 业务 ID
     */
  public void sendCommentNotification(String userId, String commentContent, 
                                      String bizType, String bizId) {
        String title = "您收到了新的评论";
      sendNotification(NotificationTypeEnum.COMMENT, userId, null, title, commentContent, bizType, bizId, null);
    }

    /**
     * 发送点赞通知
     * @param userId 接收用户 ID
     * @param likerName 点赞者名称
     * @param bizType 业务类型
     * @param bizId 业务 ID
     */
  public void sendLikeNotification(String userId, String likerName, 
                                   String bizType, String bizId) {
        String title = String.format("%s 赞了您的%s", likerName, getBizTypeName(bizType));
      sendNotification(NotificationTypeEnum.LIKE, userId, null, title, null, bizType, bizId, null);
    }

    /**
     * 通用通知发送方法
     */
    @Transactional(rollbackFor = Exception.class)
  public void sendNotification(NotificationTypeEnum type, String userId, String senderId,
                               String title, String content, String bizType, String bizId, 
                               String extraData) {
        SysNotificationEntity notification = new SysNotificationEntity();
       notification.setId(UuidUtil.generate());
       notification.setType(type.getValue());
       notification.setUserId(userId);
       notification.setSenderId(senderId);
       notification.setTitle(title);
       notification.setContent(content);
       notification.setIsRead(0); // 未读
       notification.setBizType(bizType);
       notification.setBizId(bizId);
       notification.setExtraData(extraData);
       notification.setCreateTime(LocalDateTime.now());

        sysNotificationMapper.insert(notification);

        log.info("发送通知：type={}, userId={}, title={}", type, userId, title);
    }

    /**
     * 获取用户的未读通知数量
     * @param userId 用户 ID
     * @return 未读数量
     */
  public Long getUnreadCount(String userId) {
        LambdaQueryWrapper<SysNotificationEntity> queryWrapper = new LambdaQueryWrapper<>();
       queryWrapper.eq(SysNotificationEntity::getUserId, userId)
                  .eq(SysNotificationEntity::getIsRead, 0);
     return sysNotificationMapper.selectCount(queryWrapper);
    }

    /**
     * 获取用户的通知列表
     * @param userId 用户 ID
     * @param page 页码
     * @param size 每页数量
     * @return 通知列表
     */
  public List<SysNotificationEntity> getUserNotifications(String userId, Integer page, Integer size) {
        LambdaQueryWrapper<SysNotificationEntity> queryWrapper= new LambdaQueryWrapper<>();
       queryWrapper.eq(SysNotificationEntity::getUserId, userId)
                  .orderByDesc(SysNotificationEntity::getCreateTime)
                  .last("LIMIT " + (page -1) * size + ", " + size);
     return sysNotificationMapper.selectList(queryWrapper);
    }

    /**
     * 标记通知为已读
     * @param notificationId 通知 ID
     * @param userId 用户 ID
     */
    @Transactional(rollbackFor = Exception.class)
  public void markAsRead(String notificationId, String userId) {
        SysNotificationEntity notification = sysNotificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new RuntimeException("通知不存在");
        }

        if (!notification.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作该通知");
        }

       notification.setIsRead(1);
       notification.setReadTime(LocalDateTime.now());
        sysNotificationMapper.updateById(notification);

        log.info("标记通知为已读：{}", notificationId);
    }

    /**
     * 批量标记通知为已读
     * @param userId 用户 ID
     * @param notificationIds 通知 ID 列表
     */
    @Transactional(rollbackFor = Exception.class)
  public void batchMarkAsRead(String userId, List<String> notificationIds) {
        for (String notificationId : notificationIds) {
           markAsRead(notificationId, userId);
        }
    }

    /**
     * 删除通知
     * @param notificationId 通知 ID
     * @param userId 用户 ID
     */
    @Transactional(rollbackFor = Exception.class)
  public void deleteNotification(String notificationId, String userId) {
        SysNotificationEntity notification= sysNotificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new RuntimeException("通知不存在");
        }

        if (!notification.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作该通知");
        }

        sysNotificationMapper.deleteById(notificationId);
        log.info("删除通知：{}", notificationId);
    }

    /**
     * 获取业务类型名称
     */
   private String getBizTypeName(String bizType) {
        if ("blog_post".equals(bizType)) {
         return "文章";
        } else if ("comment".equals(bizType)) {
         return "评论";
        }
      return "内容";
    }

    /**
     * 【管理员专用】获取所有通知列表（分页）
     * @param page 分页对象
     * @param type 通知类型（可选）
     * @param userId 用户 ID（可选）
     * @return 通知列表（包含用户名）
     */
  public List<Map<String, Object>> getAllNotificationsWithUsernames(Page<SysNotificationEntity> page, Integer type, String userId) {
        LambdaQueryWrapper<SysNotificationEntity> queryWrapper = new LambdaQueryWrapper<>();
        
        if (type != null) {
           queryWrapper.eq(SysNotificationEntity::getType, type);
        }
        
        if (StringUtils.hasText(userId)) {
           queryWrapper.eq(SysNotificationEntity::getUserId, userId);
        }
        
       queryWrapper.orderByDesc(SysNotificationEntity::getCreateTime);
     
     List<SysNotificationEntity> records = sysNotificationMapper.selectPage(page, queryWrapper).getRecords();
     
     // 构建返回结果，添加用户名
     List<Map<String, Object>> result = new java.util.ArrayList<>();
     for (SysNotificationEntity notification : records) {
         Map<String, Object> map = entityToMap(notification);
         
         // 查询用户名
         if (StringUtils.hasText(notification.getUserId())) {
            SysAuthIndexEntity user = sysAuthIndexMapper.selectById(notification.getUserId());
            if (user != null) {
               map.put("username", user.getUsername());
            } else {
               map.put("username", "未知用户");
            }
         } else {
            map.put("username", "所有人");
         }
         
         result.add(map);
     }
     
     return result;
    }

    /**
     * 将实体转换为 Map
     */
  private Map<String, Object> entityToMap(SysNotificationEntity entity) {
       Map<String, Object> map = new HashMap<>();
     map.put("id", entity.getId());
     map.put("title", entity.getTitle());
     map.put("type", entity.getType());
     map.put("userId", entity.getUserId());
     map.put("isRead", entity.getIsRead());
     map.put("createTime", entity.getCreateTime());
     map.put("readTime", entity.getReadTime());
     map.put("content", entity.getContent());
     return map;
    }

    /**
     * 【管理员专用】统计所有通知数量
     * @param type 通知类型（可选）
     * @param userId 用户 ID（可选）
     * @return 通知总数
     */
  public Long countAllNotifications(Integer type, String userId) {
        LambdaQueryWrapper<SysNotificationEntity> queryWrapper = new LambdaQueryWrapper<>();
        
        if (type != null) {
           queryWrapper.eq(SysNotificationEntity::getType, type);
        }
        
        if (StringUtils.hasText(userId)) {
           queryWrapper.eq(SysNotificationEntity::getUserId, userId);
        }
        
     return sysNotificationMapper.selectCount(queryWrapper);
    }

    /**
     * 【管理员专用】广播通知给所有用户
     * @param type 通知类型
     * @param title 标题
     * @param content 内容
     */
    @Transactional(rollbackFor = Exception.class)
  public void broadcastNotification(Integer type, String title, String content) {
        // TODO: 实际场景中需要查询所有用户并逐个发送
        // 这里简化处理，只记录日志
        log.info("广播通知：type={}, title={}, content={}", type, title, content);
        
        // 示例：可以创建一个系统公告类型的通知，不指定具体用户
       SysNotificationEntity notification = new SysNotificationEntity();
       notification.setId(UuidUtil.generate());
       notification.setType(type);
       notification.setUserId(null); // null 表示所有人
       notification.setTitle(title);
       notification.setContent(content);
       notification.setIsRead(0);
       notification.setCreateTime(LocalDateTime.now());
       
       sysNotificationMapper.insert(notification);
    }

    /**
     * 【管理员专用】根据 ID 删除通知（无需验证权限）
     * @param notificationId 通知 ID
     */
    @Transactional(rollbackFor = Exception.class)
  public void deleteNotificationById(String notificationId) {
       SysNotificationEntity notification = sysNotificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new RuntimeException("通知不存在");
        }

       sysNotificationMapper.deleteById(notificationId);
        log.info("管理员删除通知：{}", notificationId);
    }

    /**
     * 【管理员专用】批量删除通知
     * @param notificationIds 通知 ID 列表
     */
    @Transactional(rollbackFor = Exception.class)
  public void batchDeleteNotifications(List<String> notificationIds) {
        for (String notificationId : notificationIds) {
          deleteNotificationById(notificationId);
        }
    }

    /**
     * 【管理员专用】批量标记通知为已读（无需验证通知归属）
     * @param notificationIds 通知 ID 列表
     */
    @Transactional(rollbackFor = Exception.class)
  public void adminBatchMarkAsRead(List<String> notificationIds) {
        for (String notificationId : notificationIds) {
           SysNotificationEntity notification = sysNotificationMapper.selectById(notificationId);
            if (notification != null && notification.getIsRead() == 0) {
               notification.setIsRead(1);
               notification.setReadTime(LocalDateTime.now());
               sysNotificationMapper.updateById(notification);
            }
        }
        log.info("管理员批量标记通知为已读，数量：{}", notificationIds.size());
    }
}
