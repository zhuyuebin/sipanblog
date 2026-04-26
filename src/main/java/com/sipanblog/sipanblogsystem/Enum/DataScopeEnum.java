package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据权限范围枚举
 */
@Getter
@AllArgsConstructor
public enum DataScopeEnum implements IEnum<Integer> {
    /**
     * 全部
     */
    ALL(1, "全部 data scope"),
    
    /**
     * 本部门
     */
    DEPARTMENT(2, "本部门 data scope"),
    
    /**
     * 仅自己
     */
    SELF(3, "仅自己 data scope");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
