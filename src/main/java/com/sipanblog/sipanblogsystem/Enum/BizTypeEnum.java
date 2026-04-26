package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务类型枚举
 */
@Getter
@AllArgsConstructor
public enum BizTypeEnum implements IEnum<Integer> {
    /**
     * 默认
     */
    DEFAULT(1, "默认 biz type"),
    
    /**
     * 博文图片
     */
    BLOG_POST_IMAGE(2, "博文图片"),
    
    /**
     * 用户头像
     */
    USER_AVATAR(3, "用户头像"),
    
    /**
     * 博文附件（通用文件）
     */
    BLOG_POST_FILE(4, "博文附件");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
