package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 操作状态枚举
 */
@Getter
@AllArgsConstructor
public enum OperStatusEnum implements IEnum<Integer> {
    /**
     * 失败
     */
    FAILED(0, "失败 oper status"),
    
    /**
     * 成功
     */
    SUCCESS(1, "成功 oper status");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
