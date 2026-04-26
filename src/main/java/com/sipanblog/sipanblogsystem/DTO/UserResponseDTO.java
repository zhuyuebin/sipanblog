package com.sipanblog.sipanblogsystem.DTO;

import com.baomidou.mybatisplus.annotation.*;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Enum.UserStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户信息响应 DTO（包含实名认证状态）
 */
@Data
public class UserResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 UUID
     */
    private String id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 昵称/姓名
     */
    private String nickname;

    /**
     * 用户类型：1-注册用户，2-实名用户，3-管理员
     */
    private Integer userType;

    /**
     * 状态：0-封禁，1-正常
     */
    private Integer status;

    /**
     * 实名认证状态：0-待审核，1-已通过，2-已拒绝
     */
    private Integer realnameStatus;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 从 SysAuthIndexEntity 转换而来
     */
    public static UserResponseDTO fromEntity(SysAuthIndexEntity entity) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(entity.getId());
        dto.setUsername(entity.getUsername());
        dto.setPhone(entity.getPhone());
        dto.setEmail(entity.getEmail());
        dto.setUserType(entity.getUserType().getValue());
        dto.setStatus(entity.getStatus().getValue());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        return dto;
    }
}
