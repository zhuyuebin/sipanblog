package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * 管理员创建用户请求 DTO
 */
@Data
public class AdminUserCreateRequestDTO {

    /**
     * 用户名
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度必须在 3-50 个字符之间")
    private String username;

    /**
     * 昵称
     */
    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过 50 个字符")
    private String nickname;

    /**
     * 手机号
     */
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 邮箱
     */
    @Email(message = "邮箱格式不正确")
    private String email;

    /**
     * 用户类型：1-注册用户，2-实名用户，3-管理员
     */
    @NotNull(message = "用户类型不能为空")
    private Integer userType;

    /**
     * 角色 ID（单选）
     */
    private String roleId;

    /**
     * 用户状态：0-禁用，1-正常（默认 1）
     */
    private Integer status = 1;

    /**
     * 是否强制首次修改密码：0-否，1-是（默认 1）
     */
    private Integer isFirstLogin = 1;
}
