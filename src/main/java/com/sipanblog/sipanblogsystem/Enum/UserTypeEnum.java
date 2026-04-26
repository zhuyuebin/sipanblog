package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户类型枚举
 */
@Getter
@AllArgsConstructor
public enum UserTypeEnum implements IEnum<Integer> {
    /**
     * 未知
     */
    UNKNOWN(0, "未知 user type"),
    
    /**
     * 注册用户
     */
    REGISTER(1, "注册 user type"),
    
    /**
     * 实名用户
     */
    REALNAME(2, "实名 user type"),
    
    /**
     * 管理员
     */
    ADMIN(3, "管理员 user type");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
