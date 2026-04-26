package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysNotificationEntity;
import com.sipanblog.sipanblogsystem.Service.NotificationService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

/**
 * 通知 Controller
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

   private final NotificationService notificationService;

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
  public ResponseDTO<Long> getUnreadCount(@AuthenticationPrincipal User principal) {
        if (principal == null) {
        return ResponseDTO.error(401, "请先登录");
        }
        String userId = principal.getPassword();
       Long count = notificationService.getUnreadCount(userId);
   return ResponseDTO.success(count);
    }

    /**
     * 获取通知列表
     */
    @GetMapping("/list")
  public ResponseDTO<List<SysNotificationEntity>> getNotifications(
            @AuthenticationPrincipal User principal,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        
        if (principal == null) {
        return ResponseDTO.error(401, "请先登录");
        }
        String userId = principal.getPassword();
       List<SysNotificationEntity> notifications = notificationService.getUserNotifications(userId, page, size);
   return ResponseDTO.success(notifications);
    }

    /**
     * 标记通知为已读
     */
    @PostMapping("/{id}/read")
  public ResponseDTO<Void> markAsRead(
            @PathVariable String id,
            @AuthenticationPrincipal User principal) {
        
        if (principal == null) {
       return ResponseDTO.error(401, "请先登录");
        }
        String userId = principal.getPassword();
      notificationService.markAsRead(id, userId);
  return ResponseDTO.success("操作成功", null);
    }

    /**
     * 批量标记为已读
     */
    @PostMapping("/batch-read")
  public ResponseDTO<Void> batchMarkAsRead(
            @AuthenticationPrincipal User principal,
            @RequestBody BatchReadRequestDTO requestDTO) {
        
        if (principal == null) {
       return ResponseDTO.error(401, "请先登录");
        }
        String userId = principal.getPassword();
      notificationService.batchMarkAsRead(userId, requestDTO.getNotificationIds());
  return ResponseDTO.success("操作成功", null);
    }

    /**
     * 【管理员专用】批量标记通知为已读（无需验证通知归属）
     */
    @PostMapping("/admin/batch-read")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Void> adminBatchMarkAsRead(@RequestBody List<String> ids) {
        try {
           if (ids == null || ids.isEmpty()) {
              return ResponseDTO.error("请选择要标记的记录");
           }
          notificationService.adminBatchMarkAsRead(ids);
         return ResponseDTO.success("操作成功", null);
        } catch (Exception e) {
         return ResponseDTO.error("操作失败：" + e.getMessage());
        }
    }

    /**
     * 删除通知
     */
    @DeleteMapping("/{id}")
  public ResponseDTO<Void> deleteNotification(
            @PathVariable String id,
            @AuthenticationPrincipal User principal) {
        
        if (principal == null) {
       return ResponseDTO.error(401, "请先登录");
        }
        String userId = principal.getPassword();
      notificationService.deleteNotification(id, userId);
  return ResponseDTO.success("删除成功", null);
    }

    /**
     * 一键已读所有通知
     */
    @PostMapping("/read-all")
  public ResponseDTO<Void> readAll(@AuthenticationPrincipal User principal) {
        if (principal == null) {
       return ResponseDTO.error(401, "请先登录");
        }
        String userId = principal.getPassword();
        
        // 获取所有未读通知并标记为已读
       List<SysNotificationEntity> unreadList = notificationService.getUserNotifications(userId, 1, 1000);
       for(SysNotificationEntity notification: unreadList) {
          notificationService.markAsRead(notification.getId(), userId);
       }
       
  return ResponseDTO.success("操作成功", null);
    }

    /**
     * 批量已读请求 DTO
     */
    @Data
  public static class BatchReadRequestDTO {
      private List<String> notificationIds;
    }

    /**
     * 创建通知请求 DTO
     */
    @Data
  public static class CreateNotificationRequestDTO {
        @NotBlank(message = "标题不能为空")
       private String title;
        
        @NotBlank(message = "内容不能为空")
       private String content;
        
        private Integer type = 1; // 默认系统通知
        
       private String userId; // 接收用户 ID，为空表示发给所有人
    }

    /**
     * 【管理员专用】获取所有通知列表（分页）
     */
    @GetMapping("/admin/all-list")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Page<Map<String, Object>>> getAllNotifications(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) String userId) {
        
       Page<SysNotificationEntity> pageInfo = new Page<>(page, size);
     List<Map<String, Object>> notifications = notificationService.getAllNotificationsWithUsernames(pageInfo, type, userId);
     Page<Map<String, Object>> result = new Page<>();
     result.setRecords(notifications);
     result.setTotal(notificationService.countAllNotifications(type, userId));
     
   return ResponseDTO.success(result);
    }

    /**
     * 【管理员专用】发送通知
     */
    @PostMapping("/admin/send")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Void> sendNotification(@Valid @RequestBody CreateNotificationRequestDTO requestDTO) {
        try {
           if (requestDTO.getUserId() != null && !requestDTO.getUserId().isEmpty()) {
                // 发送给指定用户
              notificationService.sendSystemNotification(requestDTO.getUserId(), requestDTO.getTitle(), requestDTO.getContent());
            } else {
                // 发送给所有人（可以扩展为批量发送）
               notificationService.broadcastNotification(requestDTO.getType(), requestDTO.getTitle(), requestDTO.getContent());
            }
           return ResponseDTO.success("发送成功", null);
        } catch (Exception e) {
           return ResponseDTO.error("发送失败：" + e.getMessage());
        }
    }

    /**
     * 【管理员专用】删除通知（无需验证权限，管理员可删除任何通知）
     */
    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Void> adminDeleteNotification(@PathVariable String id) {
        try {
          notificationService.deleteNotificationById(id);
         return ResponseDTO.success("删除成功", null);
        } catch (Exception e) {
         return ResponseDTO.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 【管理员专用】批量删除通知
     */
    @DeleteMapping("/admin/batch-delete")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Void> adminBatchDeleteNotification(@RequestBody List<String> ids) {
        try {
           if (ids == null || ids.isEmpty()) {
              return ResponseDTO.error("请选择要删除的记录");
           }
          notificationService.batchDeleteNotifications(ids);
         return ResponseDTO.success("批量删除成功", null);
        } catch (Exception e) {
         return ResponseDTO.error("批量删除失败：" + e.getMessage());
        }
    }
}
