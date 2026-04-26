package com.sipanblog.sipanblogsystem.Utils;

import cn.hutool.core.util.IdUtil;

/**
 * UUID 工具类
 * 用于生成统一格式的 UUID 字符串作为主键 ID
 */
public class UuidUtil {

    /**
     * 生成不带横杠的 32 位 UUID
     * @return UUID 字符串
     */
    public static String generate() {
        return IdUtil.fastSimpleUUID();
    }

    /**
     * 生成带横杠的 36 位标准 UUID
     * @return UUID 字符串
     */
    public static String generateSimple() {
        return IdUtil.simpleUUID();
    }

    /**
     * 批量生成 UUID
     * @param count 数量
     * @return UUID 数组
     */
    public static String[] generateBatch(int count) {
        String[] uuids = new String[count];
        for (int i = 0; i < count; i++) {
            uuids[i] = generate();
        }
        return uuids;
    }
}
