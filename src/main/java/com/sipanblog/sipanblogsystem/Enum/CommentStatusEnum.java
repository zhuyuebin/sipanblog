package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 评论状态枚举
 */
@Getter
@AllArgsConstructor
public enum CommentStatusEnum implements IEnum<Integer> {
    /**
     * 审核中
     */
    PENDING(0, "审核中 comment status"),
    
    /**
     * 显示
     */
    SHOW(1, "显示 comment status"),
    
    /**
     * 隐藏
     */
    HIDDEN(2, "隐藏 comment status");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
