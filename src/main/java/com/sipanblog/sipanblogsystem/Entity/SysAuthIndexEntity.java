package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.UserStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 统一用户认证索引表实体类
 */
@Data
@EqualsAndHashCode(callSuper= false)
@TableName("sys_auth_index")
public class SysAuthIndexEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 用户名 (可空，如果允许纯手机登录)
     */
    private String username;

    /**
     * 手机号 (可用于登录)
     */
    private String phone;

    /**
     * 邮箱 (可用于登录)
     */
    private String email;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 加密密码
     */
    @TableField("HashPassword")
    private String hashPassword;

    /**
     * 1-注册，2-实名，3-管理员
     */
    private UserTypeEnum userType;

    /**
     * 对应详情表的 ID
     */
    private String bizUserId;

    /**
     * 0-封禁，1-正常
     */
    private UserStatusEnum status;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginTime;

    /**
     * 最后登录 IP
     */
    private String lastLoginIp;

    /**
     * 是否首次登录（需要强制修改密码）：0-否，1-是
     */
    private Integer isFirstLogin;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 逻辑删除
     */
    @TableLogic
    private Integer deleted;

    /**
     * 版本号
     */
    @Version
    private Integer version;
}
