package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实名用户详情表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("usr_realname")
public class UsrRealnameEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID (与 sys_auth_index.biz_user_id 对应)
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 手机号 (实名必填)
     */
    private String phone;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 身份证号 (AES 加密存储)
     */
    private String idCard;

    /**
     * 认证状态：0-审核中，1-已通过，2-拒绝
     */
    private CertificationStatusEnum certificationStatus;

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
