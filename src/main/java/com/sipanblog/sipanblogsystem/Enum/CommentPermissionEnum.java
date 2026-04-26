package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 是否允许评论枚举
 */
@Getter
@AllArgsConstructor
public enum CommentPermissionEnum implements IEnum<Integer> {
    /**
     * 不允许
     */
    DISABLED(0, "不允许 comment permission"),
    
    /**
     * 允许
     */
    ENABLED(1, "允许 comment permission");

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
  public static CommentPermissionEnum fromValue(Integer value) {
        for (CommentPermissionEnum permission : CommentPermissionEnum.values()) {
            if (permission.getValue().equals(value)) {
                return permission;
            }
        }
        throw new IllegalArgumentException("Invalid comment permission: " + value);
    }
}
