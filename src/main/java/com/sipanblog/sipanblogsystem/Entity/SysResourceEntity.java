package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.BizTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统资源文件表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_resource")
public class SysResourceEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 资源编号
     */
    private String resourceNo;

    /**
     * 用户 ID
     */
    private String userId;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 文件 URL
     */
    private String fileUrl;

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 宽度 (图片/视频)
     */
    private Integer width;

    /**
     * 高度 (图片/视频)
     */
    private Integer height;

    /**
     * 时长 (视频/音频，秒)
     */
    private Integer duration;

    /**
     * 业务类型
     */
    private BizTypeEnum bizType;

    /**
     * 审核状态：1-待审核，2-审核通过，3-审核不通过
     */
    private Integer auditStatus;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核人 ID
     */
    private String auditorId;

    /**
     * 审核备注（拒绝原因）
     */
    private String auditRemark;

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
