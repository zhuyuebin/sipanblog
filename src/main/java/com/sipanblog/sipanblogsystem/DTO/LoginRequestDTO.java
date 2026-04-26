package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 用户登录请求 DTO
 */
@Data
public class LoginRequestDTO {

    /**
     * 账号（用户名/手机号/邮箱）
     */
    @NotBlank(message = "账号不能为空")
    private String account;

    /**
     * 密码
     */
    @NotBlank(message = "密码不能为空")
    private String password;

    /**
     * 是否记住我（延长 token 有效期）
     */
    private Boolean rememberMe = false;

    /**
     * 密码是否已加密（前端 RSA 加密）
     */
    private Boolean encrypted = false;
}
