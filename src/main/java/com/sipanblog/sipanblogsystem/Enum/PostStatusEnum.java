package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文章状态枚举
 */
@Getter
@AllArgsConstructor
public enum PostStatusEnum implements IEnum<Integer> {
    /**
     * 草稿
     */
    DRAFT(0, "草稿 post status"),
    
    /**
     * 待审核
     */
    PENDING_AUDIT(1, "待审核 post status"),
    
    /**
     * 已发布
     */
    PUBLISHED(2, "发布 post status"),
    
    /**
     * 已拒绝
     */
    REJECTED(3, "已拒绝 post status"),
    
    /**
     * 下架
     */
    REMOVED(4, "下架");

    private final Integer value;
    private final String description;

    @Override
   public Integer getValue() {
        return this.value;
    }

    /**
     * 根据值获取枚举
     * @param value 状态值
     * @return 对应的枚举
     */
   public static PostStatusEnum fromValue(Integer value) {
        for (PostStatusEnum status : PostStatusEnum.values()) {
            if (status.getValue().equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid post status: " + value);
    }
}
