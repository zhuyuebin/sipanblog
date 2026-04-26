package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.DTO.*;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.SysPermissionEntity;
import com.sipanblog.sipanblogsystem.Entity.SysRoleEntity;
import com.sipanblog.sipanblogsystem.Entity.SysUserRoleRelEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRegisterEntity;
import com.sipanblog.sipanblogsystem.Enum.UserStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysPermissionMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysRoleMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysUserRoleRelMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRegisterMapper;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import com.sipanblog.sipanblogsystem.Utils.RsaUtil;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户认证 Service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final UsrRegisterMapper usrRegisterMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysUserRoleRelMapper sysUserRoleRelMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final PermissionService permissionService;
    private final RsaUtil rsaUtil;

    /**
     * 用户注册
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequestDTO requestDTO) {
        // 检查用户名是否已存在
        SysAuthIndexEntity existingUser = sysAuthIndexMapper.selectByAccount(requestDTO.getUsername());
        if (existingUser != null) {
            throw new RuntimeException("用户名已存在");
        }

        // 检查邮箱是否已存在
        if (requestDTO.getEmail() != null && !requestDTO.getEmail().trim().isEmpty()) {
            LambdaQueryWrapper<SysAuthIndexEntity> emailWrapper = new LambdaQueryWrapper<>();
            emailWrapper.eq(SysAuthIndexEntity::getEmail, requestDTO.getEmail().trim());
            Long emailCount = sysAuthIndexMapper.selectCount(emailWrapper);
            if (emailCount > 0) {
                throw new RuntimeException("邮箱地址 " + requestDTO.getEmail() + " 已被使用");
            }
        }

        // 检查手机号是否已存在
        if (requestDTO.getPhone() != null && !requestDTO.getPhone().trim().isEmpty()) {
            LambdaQueryWrapper<SysAuthIndexEntity> phoneWrapper = new LambdaQueryWrapper<>();
            phoneWrapper.eq(SysAuthIndexEntity::getPhone, requestDTO.getPhone().trim());
            Long phoneCount = sysAuthIndexMapper.selectCount(phoneWrapper);
            if (phoneCount > 0) {
                throw new RuntimeException("手机号 " + requestDTO.getPhone() + " 已被使用");
            }
        }

        // 生成用户 ID
        String userId = UuidUtil.generate();

        // 创建认证索引
        SysAuthIndexEntity authIndex = new SysAuthIndexEntity();
        authIndex.setId(UuidUtil.generate());
        authIndex.setUsername(requestDTO.getUsername());
        authIndex.setPhone(requestDTO.getPhone());
        authIndex.setEmail(requestDTO.getEmail());
        authIndex.setHashPassword(passwordEncoder.encode(requestDTO.getPassword()));
        authIndex.setUserType(UserTypeEnum.REGISTER);
        authIndex.setBizUserId(userId);
        authIndex.setStatus(UserStatusEnum.NORMAL);

        sysAuthIndexMapper.insert(authIndex);

        // 创建注册用户详情
        UsrRegisterEntity registerEntity = new UsrRegisterEntity();
        registerEntity.setId(userId);
        registerEntity.setNickname(requestDTO.getNickname() != null ? requestDTO.getNickname() : requestDTO.getUsername());
        registerEntity.setEmail(requestDTO.getEmail());
        registerEntity.setPhone(requestDTO.getPhone());

        usrRegisterMapper.insert(registerEntity);

        // 分配默认角色（USER）
        assignDefaultRole(authIndex.getId());
    }

    /**
     * 用户登录
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginResponseDTO login(LoginRequestDTO requestDTO) {
        // 查询用户
        SysAuthIndexEntity user = sysAuthIndexMapper.selectByAccount(requestDTO.getAccount());
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 处理密码：如果前端已加密，先解密
        String rawPassword;
        if (requestDTO.getEncrypted() != null && requestDTO.getEncrypted()) {
            // 前端已加密，需要解密
            log.info("检测到加密密码，开始 RSA 解密");
            try {
                rawPassword = rsaUtil.decrypt(requestDTO.getPassword());
                log.info("RSA 解密成功");
            } catch (Exception e) {
                log.error("RSA 解密失败", e);
                throw new RuntimeException("密码解密失败");
            }
        } else {
            // 前端未加密，直接使用
            log.warn("⚠️ 检测到明文密码传输，建议前端启用 RSA 加密");
            rawPassword = requestDTO.getPassword();
        }

        // 验证密码（使用 BCrypt）
        if (!passwordEncoder.matches(rawPassword, user.getHashPassword())) {
            throw new RuntimeException("密码错误");
        }

        // 检查用户状态
        if (user.getStatus() == UserStatusEnum.BANNED) {
            throw new RuntimeException("账号已被封禁");
        }

        log.info("用户 {} 登录系统 (userType={})", user.getUsername(), user.getUserType());

        // 生成 Token
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getUsername());

        // 获取用户信息
        UserInfoDTO userInfoDTO = buildUserInfo(user);

        // 设置是否需要修改密码标志
        Boolean needChangePassword = user.getIsFirstLogin() != null && user.getIsFirstLogin() == 1;
        userInfoDTO.setNeedChangePassword(needChangePassword);

        return LoginResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtUtil.getExpiration())
                .tokenType("Bearer")
                .userInfo(userInfoDTO)
                .build();
    }

    /**
     * 刷新 Token
     */
    public LoginResponseDTO refreshToken(String refreshToken) {
        // 验证刷新令牌
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new RuntimeException("刷新令牌无效或已过期");
        }

        // 获取用户信息
        String userId = jwtUtil.getUserIdFromToken(refreshToken);
        SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 生成新的访问令牌和刷新令牌
        String newAccessToken = jwtUtil.refreshAccessToken(refreshToken);
        String newRefreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getUsername());

        // 获取用户信息
        UserInfoDTO userInfoDTO = buildUserInfo(user);

        return LoginResponseDTO.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(jwtUtil.getExpiration())
                .tokenType("Bearer")
                .userInfo(userInfoDTO)
                .build();
    }

    /**
     * 退出登录
     */
    public void logout(String token) {
        // TODO: 可以将 token 加入黑名单，这里简化处理
        log.info("用户退出登录，token: {}", token);
    }

    /**
     * 申请密码重置
     */
    @Transactional(rollbackFor = Exception.class)
    public void requestPasswordReset(PasswordResetRequestDTO requestDTO) {
        // 查询用户
        LambdaQueryWrapper<SysAuthIndexEntity> queryWrapper= new LambdaQueryWrapper<>();
        queryWrapper.eq(SysAuthIndexEntity::getEmail, requestDTO.getEmail());
        SysAuthIndexEntity user = sysAuthIndexMapper.selectOne(queryWrapper);

        if (user == null) {
            // 为了安全，即使邮箱不存在也不提示
            log.warn("密码重置请求的邮箱不存在：{}", requestDTO.getEmail());
            return;
        }

        // 生成重置令牌（可以使用 UUID 或其他随机字符串）
        String resetToken = UuidUtil.generate();

        // TODO: 发送邮件（这里仅记录日志）
        log.info("密码重置邮件发送成功，邮箱：{}, 重置链接：http://your-domain.com/reset-password?token={}", 
                requestDTO.getEmail(), resetToken);

        // TODO: 将重置令牌保存到数据库，设置过期时间
    }

    /**
     * 重置密码
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(String resetToken, String newPassword) {
        // TODO: 验证重置令牌并更新密码
        // 这里简化处理，实际应该从数据库查询重置令牌对应的用户
    }

    /**
     * 分配默认角色（仅用于前台用户注册）
     */
    private void assignDefaultRole(String userId) {
        // 查找 USER 角色
        LambdaQueryWrapper<SysRoleEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRoleEntity::getRoleCode, "USER");
        SysRoleEntity userRole = sysRoleMapper.selectOne(queryWrapper);

        if (userRole == null) {
            log.warn("默认角色 USER 不存在，请先初始化角色数据");
            return;
        }

        // 保存用户角色关联
        SysUserRoleRelEntity userRoleRel = new SysUserRoleRelEntity();
        userRoleRel.setId(UuidUtil.generate());
        userRoleRel.setUserId(userId);
        userRoleRel.setRoleId(userRole.getId());
        
        sysUserRoleRelMapper.insert(userRoleRel);
        log.info("为用户 {} 分配默认角色 USER 成功（仅限前台访问）", userId);
    }

    /**
     * 构建用户信息
     * 核心逻辑：所有用户类型的头像都从 sys_auth_index.avatar 获取
     */
    private UserInfoDTO buildUserInfo(SysAuthIndexEntity user) {
        UserInfoDTO userInfoDTO = new UserInfoDTO();
        userInfoDTO.setUserId(user.getId());
        userInfoDTO.setUsername(user.getUsername());
        userInfoDTO.setUserType(user.getUserType().getValue());
        
        // 【核心】所有用户类型都从 sys_auth_index 获取头像
        userInfoDTO.setAvatar(user.getAvatar());

        // 【核心】所有用户类型都优先从 usr_register 表获取昵称
        UsrRegisterEntity registerEntity = usrRegisterMapper.selectById(user.getBizUserId());
        if (registerEntity != null) {
            userInfoDTO.setNickname(registerEntity.getNickname());
            userInfoDTO.setEmail(registerEntity.getEmail());
            userInfoDTO.setPhone(registerEntity.getPhone());
        }

        // 查询用户角色和权限
        List<String> roles = getUserRoles(user.getId());
        List<String> permissions = getUserPermissions(user.getId());
        
        userInfoDTO.setRoles(roles);
        userInfoDTO.setPermissions(permissions);

        return userInfoDTO;
    }

    /**
     * 获取用户角色列表
     */
   private List<String> getUserRoles(String userId) {
     return permissionService.getUserRoles(userId);
    }

    /**
     * 获取用户权限列表
     */
   private List<String> getUserPermissions(String userId) {
    return permissionService.getUserPermissions(userId);
    }
}
