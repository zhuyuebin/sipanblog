package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态枚举
 */
@Getter
@AllArgsConstructor
public enum UserStatusEnum implements IEnum<Integer> {
    /**
     * 封禁
     */
    BANNED(0, "封禁 user status"),
    
    /**
     * 正常
     */
    NORMAL(1, "正常 user status");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
