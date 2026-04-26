package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.DTO.UserInfoDTO;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrAdminEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRegisterEntity;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.NotificationTypeEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrAdminMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRealnameMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRegisterMapper;
import com.sipanblog.sipanblogsystem.Utils.AesUtil;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 实名认证服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealnameService {

    private final UsrRealnameMapper usrRealnameMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final UsrAdminMapper usrAdminMapper;
    private final UsrRegisterMapper usrRegisterMapper;
    private final AesUtil aesUtil;
    private final NotificationService notificationService;
    private final PermissionService permissionService;
    private final UserService userService;

    /**
     * 检查用户是否已实名认证
     * @param userId 用户 ID
     * @return true-已实名，false-未实名
     */
   public boolean isRealNameVerified(String userId) {
        // 查询用户信息
        SysAuthIndexEntity user= sysAuthIndexMapper.selectById(userId);
        if (user == null) {
           return false;
        }

        // 如果是管理员类型，直接返回 true（管理员默认已实名）
        if (user.getUserType() == UserTypeEnum.ADMIN) {
           return true;
        }

        // 检查用户类型是否为实名用户
        if (user.getUserType() != UserTypeEnum.REALNAME) {
           return false;
        }

        // 查询实名认证详情
        UsrRealnameEntity realnameEntity = usrRealnameMapper.selectById(user.getBizUserId());
        if (realnameEntity == null) {
           return false;
        }

        // 检查认证状态是否为已通过
       return realnameEntity.getCertificationStatus() == CertificationStatusEnum.APPROVED;
    }

    /**
     * 校验用户是否可以发布博客（需要实名认证）
     * @param userId 用户 ID
     * @throws RuntimeException 如果未实名认证
     */
   public void checkCanPublishBlog(String userId) {
        if (!isRealNameVerified(userId)) {
            throw new RuntimeException("请先完成实名认证后再发布博客");
        }
    }

    /**
     * 获取用户实名认证信息
     * @param userId 用户 ID
     * @return 实名认证信息
     */
   public UserInfoDTO getRealnameInfo(String userId) {
        SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
       if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        UserInfoDTO userInfoDTO = new UserInfoDTO();
        userInfoDTO.setUserId(userId);
        userInfoDTO.setUsername(user.getUsername());
        userInfoDTO.setUserType(user.getUserType().getValue());
        
        // 【核心】所有用户类型都从 sys_auth_index 获取头像
        userInfoDTO.setAvatar(user.getAvatar());
        userInfoDTO.setPhone(user.getPhone());
        userInfoDTO.setEmail(user.getEmail());

        // 根据用户类型查询对应的详情信息
       if (user.getUserType() == UserTypeEnum.REALNAME) {
            UsrRealnameEntity realnameEntity = usrRealnameMapper.selectById(user.getBizUserId());
           if (realnameEntity != null) {
                userInfoDTO.setNickname(realnameEntity.getNickname());
                // 设置实名认证状态
                if (realnameEntity.getCertificationStatus() != null) {
                    userInfoDTO.setRealnameStatus(realnameEntity.getCertificationStatus().getValue());
                }
                // 如果详情表中有手机号/邮箱，优先使用详情表的
                if (realnameEntity.getPhone() != null) {
                    userInfoDTO.setPhone(realnameEntity.getPhone());
                }
                if (realnameEntity.getEmail() != null) {
                    userInfoDTO.setEmail(realnameEntity.getEmail());
                }
            }
        } else if (user.getUserType() == UserTypeEnum.ADMIN) {
            // 管理员类型，从 usr_admin 表获取 adminName
            UsrAdminEntity adminEntity = usrAdminMapper.selectById(user.getBizUserId());
            if (adminEntity != null) {
                userInfoDTO.setNickname(adminEntity.getAdminName());
            }
            // 管理员默认已实名认证
            userInfoDTO.setRealnameStatus(CertificationStatusEnum.APPROVED.getValue());
        } else {
            // 注册用户类型，从 usr_register 表获取 nickname
            UsrRegisterEntity registerEntity = usrRegisterMapper.selectById(user.getBizUserId());
            if (registerEntity != null) {
                userInfoDTO.setNickname(registerEntity.getNickname());
                // 如果详情表中有手机号/邮箱，优先使用详情表的
                if (registerEntity.getPhone() != null) {
                    userInfoDTO.setPhone(registerEntity.getPhone());
                }
                if (registerEntity.getEmail() != null) {
                    userInfoDTO.setEmail(registerEntity.getEmail());
                }
            }
            // 查询是否有实名认证记录（可能是待审核或已拒绝状态）
            // usr_realname 表的 id 字段对应 sys_auth_index 表的 biz_user_id
            UsrRealnameEntity pendingRealname = usrRealnameMapper.selectById(user.getBizUserId());
            if (pendingRealname != null) {
                userInfoDTO.setRealnameStatus(pendingRealname.getCertificationStatus().getValue());
            }
            // 如果没有记录，realnameStatus 为 null，表示未认证
        }

        // 获取用户角色和权限列表
        userInfoDTO.setRoles(permissionService.getUserRoles(userId));
        userInfoDTO.setPermissions(permissionService.getUserPermissions(userId));

      return userInfoDTO;
    }

    /**
     * 提交实名认证申请
     * @param userId 用户 ID
     * @param realName 真实姓名
     * @param idCard 身份证号
     * @param phone 手机号
     * @param nickname 昵称
     */
    @Transactional(rollbackFor = Exception.class)
   public void submitRealnameApplication(String userId, String realName, String idCard, 
                                        String phone, String nickname) {
        SysAuthIndexEntity user= sysAuthIndexMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 检查是否已经提交过实名认证
       UsrRealnameEntity existingRealname = null;
        if (user.getUserType() == UserTypeEnum.REALNAME) {
           existingRealname = usrRealnameMapper.selectById(user.getBizUserId());
            if (existingRealname != null && 
               existingRealname.getCertificationStatus() != CertificationStatusEnum.REJECTED) {
                throw new RuntimeException("实名认证申请已提交，请等待审核结果");
            }
        }

        // 生成实名用户 ID
        String realnameId = UuidUtil.generate();

        // 创建或更新实名认证信息
        UsrRealnameEntity realnameEntity = new UsrRealnameEntity();
       realnameEntity.setId(realnameId);
       realnameEntity.setRealName(realName);
       realnameEntity.setIdCard(aesUtil.encrypt(idCard)); // AES 加密存储身份证号
       realnameEntity.setPhone(phone);
       realnameEntity.setNickname(nickname);
      
      realnameEntity.setCertificationStatus(CertificationStatusEnum.PENDING);

        if (existingRealname != null) {
            // 更新现有记录
            usrRealnameMapper.updateById(realnameEntity);
        } else {
            // 插入新记录
            usrRealnameMapper.insert(realnameEntity);
        }

        // ✅ 已优化：头像已在上面从 usr_register 同步到 usr_realname，无需额外操作
        // 保持 usr_register 表的头像不变，因为它是原始数据源

        // 更新用户类型为实名用户，并同步头像到 sys_auth_index
        user.setUserType(UserTypeEnum.REALNAME);
        user.setBizUserId(realnameId);
        // 从 sys_auth_index 获取头像（已在创建时设置）
        sysAuthIndexMapper.updateById(user);

        log.info("用户 {} 提交实名认证申请，头像信息已保留在 sys_auth_index", userId);
        
        // 发送系统通知给所有管理员（有新的实名认证待审核）
        notifyAdminsForNewApplication(userId, realnameEntity.getNickname());
    }

    /**
     * 通知所有管理员有新的实名认证申请
     * @param userId 申请用户 ID
     * @param nickname 申请人昵称
     */
    private void notifyAdminsForNewApplication(String userId, String nickname) {
        try {
            // 获取所有管理员用户 ID 列表
            List<String> adminIds = userService.getAllAdminUserIds();
            
            if (adminIds == null || adminIds.isEmpty()) {
                log.warn("系统中没有可用的管理员账号，无法发送通知");
                return;
            }
            
            // 给每个管理员发送通知
            for (String adminId : adminIds) {
                notificationService.sendAuditNotification(
                    adminId,
                    "新的实名认证申请",
                    String.format("用户 %s 提交了实名认证申请，请及时审核。", nickname != null ? nickname : "未知用户"),
                    "realname_audit",
                    userId
                );
            }
            
            log.info("已向 {} 位管理员发送实名认证申请通知", adminIds.size());
        } catch (Exception e) {
            log.error("发送管理员通知失败", e);
            // 不抛出异常，避免影响主流程
        }
    }
}
