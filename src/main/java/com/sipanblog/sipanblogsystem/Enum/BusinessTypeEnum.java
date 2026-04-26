package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务操作类型枚举
 */
@Getter
@AllArgsConstructor
public enum BusinessTypeEnum implements IEnum<Integer> {
    /**
     * 其它
     */
    OTHER(0, "其它 business type"),
    
    /**
     * 新增
     */
    INSERT(1, "新增 business type"),
    
    /**
     * 修改
     */
    UPDATE(2, "修改 business type"),
    
    /**
     * 删除
     */
    DELETE(3, "删除 business type"),
    
    /**
     * 导出
     */
    EXPORT(4, "导出 business type"),
    
    /**
     * 导入
     */
    IMPORT(5, "导入 business type"),
    
    /**
     * 授权
     */
    GRANT(6, "授权 business type");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
