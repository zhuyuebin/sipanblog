package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 评论举报审核结果枚举
 */
@Getter
@AllArgsConstructor
public enum AuditResultEnum implements IEnum<Integer> {
    /**
     * 待处理
     */
    PENDING(0, "待处理"),
    
    /**
     * 举报成立
     */
    ESTABLISHED(1, "举报成立"),
    
    /**
     * 举报不成立
     */
    NOT_ESTABLISHED(2, "举报不成立");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }

    /**
     * 根据值获取枚举
     */
    public static AuditResultEnum fromValue(Integer value) {
        for (AuditResultEnum result : AuditResultEnum.values()) {
            if (result.getValue().equals(value)) {
                return result;
            }
        }
        throw new IllegalArgumentException("Invalid audit result: " + value);
    }
}
