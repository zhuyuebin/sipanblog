package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import java.util.List;

/**
 * 用户信息 DTO
 */
@Data
public class UserInfoDTO {

    /**
     * 用户 ID
     */
    private String userId;

    /**
     * 用户名
     */
    private String username;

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
     * 用户类型
     */
    private Integer userType;

    /**
     * 实名认证状态 (0-待审核，1-已通过，2-已拒绝)
     */
    private Integer realnameStatus;

    /**
     * 角色列表
     */
    private List<String> roles;

    /**
     * 权限列表
     */
  private List<String> permissions;

    /**
     * 是否需要首次修改密码
     */
  private Boolean needChangePassword;

    /**
     * 创建时间
     */
  private String createTime;
}
