package com.sipanblog.sipanblogsystem.Enum;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 是否置顶枚举
 */
@Getter
@AllArgsConstructor
public enum TopStatusEnum implements IEnum<Integer> {
    /**
     * 不置顶
     */
    NOT_TOP(0, "不置顶 top status"),
    
    /**
     * 置顶
     */
    TOP(1, "置顶 top status");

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
  public static TopStatusEnum fromValue(Integer value) {
        for (TopStatusEnum status : TopStatusEnum.values()) {
            if (status.getValue().equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid top status: " + value);
    }
}
