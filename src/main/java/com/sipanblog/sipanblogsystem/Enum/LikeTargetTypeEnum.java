package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 点赞目标类型枚举
 */
@Getter
@AllArgsConstructor
public enum LikeTargetTypeEnum implements IEnum<Integer> {
    /**
     * 文章
     */
    POST(1, "文章 like target type"),
    
    /**
     * 评论
     */
    COMMENT(2, "评论 like target type");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }

    /**
     * 根据 value 获取枚举
     */
    public static LikeTargetTypeEnum getEnumByValue(Integer value) {
        for (LikeTargetTypeEnum type : values()) {
            if (type.getValue().equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid like target type: " + value);
    }
}
