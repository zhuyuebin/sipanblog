package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户角色关联表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_user_role_rel")
public class SysUserRoleRelEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 用户 ID (关联 sys_auth_index.id)
     */
    private String userId;

    /**
     * 角色 ID
     */
    private String roleId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 逻辑删除
     */
    @TableLogic
    private Integer deleted;
}
