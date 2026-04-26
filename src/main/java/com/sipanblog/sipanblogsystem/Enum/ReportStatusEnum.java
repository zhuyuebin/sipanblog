package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 评论举报状态枚举
 */
@Getter
@AllArgsConstructor
public enum ReportStatusEnum implements IEnum<Integer> {
    /**
     * 待审核
     */
    PENDING(0, "待审核"),
    
    /**
     * 已处理
     */
    PROCESSED(1, "已处理"),
    
    /**
     * 已忽略
     */
    IGNORED(2, "已忽略");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }

    /**
     * 根据值获取枚举
     */
    public static ReportStatusEnum fromValue(Integer value) {
        for (ReportStatusEnum status : ReportStatusEnum.values()) {
            if (status.getValue().equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid report status: " + value);
    }
}
