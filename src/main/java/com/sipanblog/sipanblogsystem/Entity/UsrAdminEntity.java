package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.DataScopeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 管理员用户详情表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("usr_admin")
public class UsrAdminEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID (与 sys_auth_index.biz_user_id 对应)
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 管理员显示名
     */
    private String adminName;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 角色编码 (如：SUPER_ADMIN, CONTENT_ADMIN)
     */
    private String roleCode;

    /**
     * 数据权限范围：1-全部，2-本部门，3-仅自己
     */
    private DataScopeEnum dataScope;

    /**
     * 最后操作时间
     */
    private LocalDateTime lastOperateTime;

    /**
     * 最后操作模块
     */
    private String lastOperateModule;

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
