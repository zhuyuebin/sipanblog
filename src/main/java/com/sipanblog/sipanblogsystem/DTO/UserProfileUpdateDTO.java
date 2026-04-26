package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

/**
 * 用户资料更新 DTO
 */
@Data
public class UserProfileUpdateDTO {
    
    /**
     * 昵称
     */
    private String nickname;
    
    /**
     * 手机号
     */
    private String phone;
    
    /**
     * 邮箱
     */
    private String email;
    
    /**
     * 头像路径
     */
    private String avatar;
}
