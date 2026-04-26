package com.sipanblog.sipanblogsystem.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Enum.BusinessTypeEnum;
import com.sipanblog.sipanblogsystem.Enum.OperStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统操作日志表实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_oper_log")
public class SysOperLogEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 操作用户 ID (关联 sys_auth_index.id，允许为空表示匿名或系统任务)
     */
    private String userId;

    /**
     * 用户类型冗余：0-未知，1-注册，2-实名，3-管理员 (方便快速筛选)
     */
    private UserTypeEnum userType;

    /**
     * 操作用户名冗余 (快照，防止用户改名后日志对不上)
     */
    private String username;

    /**
     * 功能模块 (如：用户管理，博客文章，系统配置)
     */
    private String module;

    /**
     * 业务类型 (0-其它，1-新增，2-修改，3-删除，4-导出，5-导入，6-授权)
     */
    private BusinessTypeEnum businessType;

    /**
     * 请求方法 (类名。方法名)
     */
    private String method;

    /**
     * 请求方式 (GET, POST, PUT, DELETE)
     */
    private String requestMethod;

    /**
     * 操作名称/描述 (如：新增文章，删除评论)
     */
    private String operName;

    /**
     * 请求 URL
     */
    private String operUrl;

    /**
     * 主机地址
     */
    private String operIp;

    /**
     * 操作地点 (通过 IP 解析)
     */
    private String operLocation;

    /**
     * 浏览器/客户端标识
     */
    private String userAgent;

    /**
     * 请求参数 (JSON 格式)
     */
    private String operParam;

    /**
     * 返回结果 (JSON 格式，建议只存关键信息或错误信息，避免过大)
     */
    private String jsonResult;

    /**
     * 操作状态 (0-失败，1-成功)
     */
    private OperStatusEnum status;

    /**
     * 错误消息 (如果失败)
     */
    private String errorMsg;

    /**
     * 消耗时间 (毫秒)
     */
    private Long costTime;

    /**
     * 操作时间
     */
    private LocalDateTime operTime;

    /**
     * 记录创建时间 (通常同 oper_time)
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 逻辑删除 (日志通常物理删除或归档，此字段可选)
     */
    @TableLogic
    private Integer deleted;

    /**
     * 版本号
     */
    @Version
    private Integer version;
}
