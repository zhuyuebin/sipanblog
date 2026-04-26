package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 实名认证状态枚举
 */
@Getter
@AllArgsConstructor
public enum CertificationStatusEnum implements IEnum<Integer> {
    /**
     * 审核中
     */
    PENDING(0, "审核中 certification status"),
    
    /**
     * 已通过
     */
    APPROVED(1, "已通过 certification status"),
    
    /**
     * 拒绝
     */
    REJECTED(2, "拒绝 certification status");

    private final Integer value;
    private final String description;

    @Override
    public Integer getValue() {
        return this.value;
    }
}
