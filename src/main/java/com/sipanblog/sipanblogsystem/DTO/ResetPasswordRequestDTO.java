package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import jakarta.validation.constraints.Size;

/**
 * 重置密码请求 DTO
 */
@Data
public class ResetPasswordRequestDTO {

    /**
     * 新密码（可选，如果不传则使用默认密码 123456）
     */
    @Size(min = 6, max = 20, message = "密码长度必须在 6-20 个字符之间")
    private String newPassword;
}
