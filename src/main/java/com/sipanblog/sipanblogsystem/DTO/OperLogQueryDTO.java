package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

/**
 * 操作日志查询参数 DTO
 */
@Data
public class OperLogQueryDTO {

    /**
     * 当前页码
     */
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    private Integer pageSize = 10;

    /**
     * 操作用户 ID（可选）
     */
    private String userId;

    /**
     * 用户名关键词（模糊查询）
     */
    private String usernameKeyword;

    /**
     * 功能模块（如：用户管理，博客文章）
     */
    private String module;

    /**
     * 业务类型（1-新增，2-修改，3-删除，4-导出，5-导入，6-授权）
     */
    private Integer businessType;

    /**
     * 操作状态（0-失败，1-成功）
     */
    private Integer status;

    /**
     * 开始时间
     */
    private String startTime;

    /**
     * 结束时间
     */
    private String endTime;

    /**
     * 排序字段
     */
    private String orderBy = "oper_time";

    /**
     * 排序方式：asc, desc
     */
    private String order = "desc";
}
