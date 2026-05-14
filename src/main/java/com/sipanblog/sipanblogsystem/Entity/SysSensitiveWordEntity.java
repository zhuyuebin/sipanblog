package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 敏感词配置实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_sensitive_word")
public class SysSensitiveWordEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 敏感词内容
     */
    private String word;

    /**
     * 分类：general-通用, ad-广告, spam-灌水, illegal-违规, abuse-人身攻击
     */
    private String category;

    /**
     * 风险等级：1-低, 2-中, 3-高, 4-严重
     */
    private Integer riskLevel;

    /**
     * 权重分值（检测到该词增加的风险分）
     */
    private Integer weight;

    /**
     * 描述/说明
     */
    private String description;

    /**
     * 状态：0-禁用, 1-启用
     */
    private Integer status;

    /**
     * 创建人ID
     */
    private String createBy;

    /**
     * 更新人ID
     */
    private String updateBy;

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
