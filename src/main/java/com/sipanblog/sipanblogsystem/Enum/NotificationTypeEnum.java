package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知类型枚举
 */
@Getter
@AllArgsConstructor
public enum NotificationTypeEnum implements IEnum<Integer> {
    /**
     * 系统通知
     */
    SYSTEM(1, "系统通知"),
    
    /**
     * 审核通知
     */
    AUDIT(2, "审核通知"),
    
    /**
     * 私信
     */
    PRIVATE_MESSAGE(3, "私信"),
    
    /**
     * 评论通知
     */
    COMMENT(4, "评论通知"),
    
    /**
     * 点赞通知
     */
    LIKE(5, "点赞通知");

    private final Integer value;
    private final String description;

    @Override
   public Integer getValue() {
      return this.value;
    }
}
