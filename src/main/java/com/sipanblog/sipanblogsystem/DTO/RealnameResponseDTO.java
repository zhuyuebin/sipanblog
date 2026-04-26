package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 实名认证响应 DTO
 */
@Data
public class RealnameResponseDTO {
    
    /**
     * 主键 ID
     */
    private String id;
    
    /**
     * 昵称
     */
    private String nickname;
    
    /**
     * 头像
     */
    private String avatar;
    
    /**
     * 邮箱
     */
    private String email;
    
    /**
     * 手机号
     */
    private String phone;
    
    /**
     * 真实姓名
     */
    private String realName;
    
    /**
     * 身份证号（脱敏后）
     */
    private String idCard;
    
    /**
     * 认证状态值：0-审核中，1-已通过，2-拒绝
     */
    private Integer certificationStatus;
    
    /**
     * 认证状态文本：待审核、已通过、已拒绝
     */
    private String certificationStatusText;
    
    /**
     * 认证通过时间
     */
    private LocalDateTime certificationTime;
    
    /**
     * 个人简介
     */
    private String bio;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
