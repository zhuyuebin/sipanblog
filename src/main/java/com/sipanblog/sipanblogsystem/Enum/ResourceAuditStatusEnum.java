package com.sipanblog.sipanblogsystem.Enum;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 资源审核状态枚举
 */
@Getter
@AllArgsConstructor
public enum ResourceAuditStatusEnum {
    
    /**
     * 待审核
     */
    PENDING(1, "待审核"),
    
    /**
     * 审核通过
     */
    APPROVED(2, "审核通过"),
    
    /**
     * 审核不通过
     */
    REJECTED(3, "审核不通过");
    
    private final Integer value;
    private final String description;
    
    /**
     * 根据值获取枚举
     * @param value 状态值
     * @return 枚举对象
     */
    public static ResourceAuditStatusEnum fromValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (ResourceAuditStatusEnum status : values()) {
            if (status.getValue().equals(value)) {
                return status;
            }
        }
        return null;
    }
}
