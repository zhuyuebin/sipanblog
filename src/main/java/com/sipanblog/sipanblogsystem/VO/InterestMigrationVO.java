package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;

/**
 * 兴趣迁移VO（桑基图数据）
 */
@Data
public class InterestMigrationVO {
    /**
     * 源标签名称
     */
    private String sourceTag;
    
    /**
     * 目标标签名称
     */
    private String targetTag;
    
    /**
     * 迁移用户数
     */
    private Long userCount;
}
