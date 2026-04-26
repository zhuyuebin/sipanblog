package com.sipanblog.sipanblogsystem.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 点赞操作结果 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LikeActionDTO {

    /**
     * 是否点赞成功（true-点赞，false-取消点赞）
     */
    private Boolean liked;

    /**
     * 当前总点赞数
     */
    private Long totalLikes;

    /**
     * 消息提示
     */
    private String message;
}
