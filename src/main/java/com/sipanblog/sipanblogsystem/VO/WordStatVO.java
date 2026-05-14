package com.sipanblog.sipanblogsystem.VO;

import lombok.Data;

/**
 * 敏感词统计VO
 */
@Data
public class WordStatVO {
    /**
     * 词汇
     */
    private String word;
    
    /**
     * 出现次数
     */
    private Integer count;
}
