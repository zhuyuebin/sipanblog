package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.AdminUserCreateRequestDTO;
import com.sipanblog.sipanblogsystem.DTO.UserResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.SysRoleEntity;
import com.sipanblog.sipanblogsystem.Entity.SysUserRoleRelEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrAdminEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRegisterEntity;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysRoleMapper;
import com.sipanblog.sipanblogsystem.Mapper.SysUserRoleRelMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrAdminMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRealnameMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRegisterMapper;
import com.sipanblog.sipanblogsystem.Utils.PasswordEncoderUtil;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final UsrRegisterMapper usrRegisterMapper;
    private final UsrAdminMapper usrAdminMapper;
    private final UsrRealnameMapper usrRealnameMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleRelMapper sysUserRoleRelMapper;

    /**
     * 管理员创建用户
     * @param requestDTO 请求参数
     * @return 用户 ID
     */
    @Transactional(rollbackFor = Exception.class)
   public String createUser(AdminUserCreateRequestDTO requestDTO) {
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
        // 默认密码为 123456
        authIndex.setHashPassword(PasswordEncoderUtil.encode("123456"));
       authIndex.setUserType(getUserTypeEnum(requestDTO.getUserType()));
        authIndex.setBizUserId(userId);
        authIndex.setStatus(UserStatusEnum.NORMAL);
        // 设置首次登录标志
        authIndex.setIsFirstLogin(requestDTO.getIsFirstLogin() != null ? requestDTO.getIsFirstLogin() : 1);
        // 设置默认头像
        authIndex.setAvatar("/default/avatar.png");

        sysAuthIndexMapper.insert(authIndex);

        log.info("管理员创建用户：{}, 邮箱：{}, 手机号：{}", 
                requestDTO.getUsername(), requestDTO.getEmail(), requestDTO.getPhone());

        // 根据用户类型创建对应的详情记录
        if (requestDTO.getUserType() == UserTypeEnum.ADMIN.getValue()) {
            // 创建管理员详情
            UsrAdminEntity adminDetail = new UsrAdminEntity();
            adminDetail.setId(userId);
            adminDetail.setAdminName(requestDTO.getNickname() != null ? requestDTO.getNickname() : requestDTO.getUsername());
            adminDetail.setRoleCode("ADMIN");
            usrAdminMapper.insert(adminDetail);
        } else {
            // 创建注册用户详情
            UsrRegisterEntity registerEntity = new UsrRegisterEntity();
           registerEntity.setId(userId);
           registerEntity.setNickname(requestDTO.getNickname() != null ? requestDTO.getNickname() : requestDTO.getUsername());
           registerEntity.setEmail(requestDTO.getEmail());
           registerEntity.setPhone(requestDTO.getPhone());
            usrRegisterMapper.insert(registerEntity);
        }

        // 分配角色（单选）
        if (requestDTO.getRoleId() != null && !requestDTO.getRoleId().trim().isEmpty()) {
            assignSingleRole(authIndex.getId(), requestDTO.getRoleId());
            log.info("为用户 {} 分配指定角色：{}", authIndex.getId(), requestDTO.getRoleId());
        } else {
            // 如果没有选择角色，分配默认角色
            assignDefaultRole(authIndex.getId(), requestDTO.getUserType());
            log.info("为用户 {} 分配默认角色（userType={}）", authIndex.getId(), requestDTO.getUserType());
        }
        
        // 【关键修复】如果用户类型是管理员(userType=3)，确保一定分配了 ADMIN 角色
        if (requestDTO.getUserType() == UserTypeEnum.ADMIN.getValue()) {
            boolean hasAdminRole = checkUserRole(authIndex.getId(), "ADMIN");
            if (!hasAdminRole) {
                log.warn("⚠️ 检测到管理员用户 {} 没有 ADMIN 角色，正在强制分配...", authIndex.getId());
                forceAssignAdminRole(authIndex.getId());
                log.info("✅ 已为管理员用户 {} 强制分配 ADMIN 角色", authIndex.getId());
            }
        }

        log.info("管理员创建用户：{}, 用户类型：{}", requestDTO.getUsername(), requestDTO.getUserType());
        
       return authIndex.getId();
    }

    /**
     * 分页查询用户列表
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param userType 用户类型（可选）
     * @param keyword 关键词（用户名/手机号/邮箱）
     * @return 分页结果（包含实名认证状态）
     */
   public Page<UserResponseDTO> listUsers(Integer pageNum, Integer pageSize, 
                                               Integer userType, String keyword) {
        Page<SysAuthIndexEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysAuthIndexEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 按用户类型查询
        if (userType != null) {
            wrapper.eq(SysAuthIndexEntity::getUserType, getUserTypeEnum(userType));
        }
        
        // 关键词模糊查询
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w
                .like(SysAuthIndexEntity::getUsername, keyword)
                .or()
                .like(SysAuthIndexEntity::getPhone, keyword)
                .or()
                .like(SysAuthIndexEntity::getEmail, keyword)
            );
        }
        
        // 按创建时间倒序
        wrapper.orderByDesc(SysAuthIndexEntity::getCreateTime);
        
        Page<SysAuthIndexEntity> result = sysAuthIndexMapper.selectPage(page, wrapper);
        
        // 转换为 UserResponseDTO 并添加实名认证状态
        Page<UserResponseDTO> dtoPage = new Page<>(pageNum, pageSize);
        List<UserResponseDTO> dtoList = new ArrayList<>();
        
        for (SysAuthIndexEntity user : result.getRecords()) {
            try {
                UserResponseDTO dto = UserResponseDTO.fromEntity(user);
                
                // 获取昵称
                if (user.getUserType() == UserTypeEnum.ADMIN) {
                    UsrAdminEntity admin = usrAdminMapper.selectById(user.getBizUserId());
                    if (admin != null) {
                        dto.setNickname(admin.getAdminName());
                    }
                } else if (user.getUserType() == UserTypeEnum.REALNAME) {
                    UsrRealnameEntity realname = usrRealnameMapper.selectById(user.getBizUserId());
                    if (realname != null) {
                        dto.setNickname(realname.getNickname());
                        dto.setRealnameStatus(realname.getCertificationStatus().getValue());
                    }
                } else {
                    UsrRegisterEntity register = usrRegisterMapper.selectById(user.getBizUserId());
                    if (register != null) {
                        dto.setNickname(register.getNickname());
                    }
                }
                
                dtoList.add(dto);
            } catch (Exception e) {
                log.error("转换用户 {} 信息失败", user.getId(), e);
            }
        }
        
        dtoPage.setRecords(dtoList);
        dtoPage.setTotal(result.getTotal());
        dtoPage.setSize(result.getSize());
        dtoPage.setCurrent(result.getCurrent());
        
       return dtoPage;
    }

    /**
     * 获取所有管理员用户 ID 列表
     * @return 管理员用户 ID 列表
     */
   public List<String> getAllAdminUserIds() {
        // 查询所有管理员类型的用户
        LambdaQueryWrapper<SysAuthIndexEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysAuthIndexEntity::getUserType, UserTypeEnum.ADMIN)
                   .eq(SysAuthIndexEntity::getStatus, UserStatusEnum.NORMAL);
        
        List<SysAuthIndexEntity> admins = sysAuthIndexMapper.selectList(queryWrapper);
        
        return admins.stream()
                .map(SysAuthIndexEntity::getId)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 根据 ID 获取用户信息
     * @param userId 用户 ID
     * @return 用户信息
     */
   public SysAuthIndexEntity getUserById(String userId) {
       return sysAuthIndexMapper.selectById(userId);
    }

    /**
     * 更新用户信息
     * @param userId 用户 ID
     * @param requestDTO 请求参数
     */
    @Transactional(rollbackFor = Exception.class)
   public void updateUser(String userId, AdminUserCreateRequestDTO requestDTO) {
       SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 如果修改了用户名，检查是否重复
        if (!user.getUsername().equals(requestDTO.getUsername())) {
           SysAuthIndexEntity existingUser = sysAuthIndexMapper.selectByAccount(requestDTO.getUsername());
            if (existingUser != null && !existingUser.getId().equals(userId)) {
                throw new RuntimeException("用户名已存在");
            }
        }

        // 处理用户类型变更的联动逻辑
        Integer originalUserType = user.getUserType().getValue();
        Integer newUserType = requestDTO.getUserType();
        
        if (originalUserType != null && newUserType != null && !originalUserType.equals(newUserType)) {
            handleUserTypeChange(userId, user.getBizUserId(), originalUserType, newUserType);
        }

        user.setUsername(requestDTO.getUsername());
        user.setPhone(requestDTO.getPhone());
        user.setEmail(requestDTO.getEmail());
        if (requestDTO.getUserType() != null) {
           user.setUserType(getUserTypeEnum(requestDTO.getUserType()));
        }
        if (requestDTO.getStatus() != null) {
           user.setStatus(getStatusEnum(requestDTO.getStatus()));
        }
        user.setUpdateTime(LocalDateTime.now());

        sysAuthIndexMapper.updateById(user);

        // 🔥 关键修复：更新用户详情表时，过滤掉无效的昵称（如 '-'、空字符串等）
        String validNickname = requestDTO.getNickname();
        if (validNickname != null && (validNickname.trim().isEmpty() || "-".equals(validNickname.trim()))) {
            validNickname = null; // 如果昵称为空或为'-'，则不更新昵称字段
            log.info("⚠️ 检测到无效昵称 '{}'，将不更新昵称字段，userId={}", requestDTO.getNickname(), userId);
        }
        updateUserInfo(userId, validNickname, null);

        log.info("更新用户信息：{}, 原用户类型：{}, 新用户类型：{}", userId, originalUserType, newUserType);
    }

    /**
     * 删除用户
     * @param userId 用户 ID
     */
    @Transactional(rollbackFor = Exception.class)
   public void deleteUser(String userId) {
       SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 逻辑删除用户
        sysAuthIndexMapper.deleteById(userId);

        log.info("删除用户：{}", userId);
    }

    /**
     * 重置用户密码
     * @param userId 用户 ID
     * @param newPassword 新密码
     */
    @Transactional(rollbackFor = Exception.class)
   public void resetPassword(String userId, String newPassword) {
       SysAuthIndexEntity user= sysAuthIndexMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        user.setHashPassword(PasswordEncoderUtil.encode(newPassword));
        // 重置后设置为首次登录，需要修改密码
        user.setIsFirstLogin(1);
        user.setUpdateTime(LocalDateTime.now());

        sysAuthIndexMapper.updateById(user);

        log.info("管理员重置用户密码：{}", userId);
    }

    /**
     * 用户修改密码（首次登录强制修改）
     * @param userId 用户 ID
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     */
    @Transactional(rollbackFor = Exception.class)
   public void changePassword(String userId, String oldPassword, String newPassword) {
       SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 验证旧密码
        if (!PasswordEncoderUtil.matches(oldPassword, user.getHashPassword())) {
            throw new RuntimeException("旧密码错误");
        }

        // 更新密码
        user.setHashPassword(PasswordEncoderUtil.encode(newPassword));
        // 修改完成后，取消首次登录标志
        user.setIsFirstLogin(0);
        user.setUpdateTime(LocalDateTime.now());

        sysAuthIndexMapper.updateById(user);

        log.info("用户修改密码：{}", userId);
    }

    /**
     * 检查是否需要修改密码
     * @param userId 用户 ID
     * @return true-需要修改，false-不需要修改
     */
   public boolean needChangePassword(String userId) {
       SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
        if (user == null) {
           return false;
        }
       return user.getIsFirstLogin() != null && user.getIsFirstLogin() == 1;
    }

    /**
     * 获取管理员详情
     */
    public UsrAdminEntity getAdminDetail(String bizUserId) {
        return usrAdminMapper.selectById(bizUserId);
    }

    /**
     * 获取实名用户详情
     */
    public UsrRealnameEntity getRealnameDetail(String bizUserId) {
        return usrRealnameMapper.selectById(bizUserId);
    }

    /**
     * 获取注册用户详情
     */
    public UsrRegisterEntity getRegisterDetail(String bizUserId) {
        return usrRegisterMapper.selectById(bizUserId);
    }

    /**
     * 分配单个角色（由超级管理员操作）
     */
    private void assignSingleRole(String userId, String roleId) {
        // 先删除用户的所有角色关联
        LambdaQueryWrapper<SysUserRoleRelEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUserRoleRelEntity::getUserId, userId);
        sysUserRoleRelMapper.delete(queryWrapper);
        
        // 添加新的角色关联
       SysUserRoleRelEntity rel = new SysUserRoleRelEntity();
       rel.setId(UuidUtil.generate());
       rel.setUserId(userId);
       rel.setRoleId(roleId);
        sysUserRoleRelMapper.insert(rel);
        
        log.info("为用户 {} 分配角色成功，角色 ID: {}", userId, roleId);
    }

    /**
     * 分配角色（多选，已废弃）
     */
    @Deprecated
    private void assignRoles(String userId, List<String> roleIds) {
        for (String roleId : roleIds) {
           SysUserRoleRelEntity rel = new SysUserRoleRelEntity();
           rel.setId(UuidUtil.generate());
           rel.setUserId(userId);
           rel.setRoleId(roleId);
            sysUserRoleRelMapper.insert(rel);
        }
    }

    /**
     * 分配默认角色
     */
    private void assignDefaultRole(String userId, Integer userType) {
        log.info("🔍 开始分配默认角色：userId={}, userType={}", userId, userType);
        
        String roleCode = "USER";
        if (userType == UserTypeEnum.ADMIN.getValue()) {
            roleCode = "ADMIN";
            log.info("✅ 检测到管理员类型，准备分配 ADMIN 角色");
        }

        LambdaQueryWrapper<SysRoleEntity> queryWrapper= new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRoleEntity::getRoleCode, roleCode);
       SysRoleEntity role = sysRoleMapper.selectOne(queryWrapper);

        if (role != null) {
           SysUserRoleRelEntity rel = new SysUserRoleRelEntity();
           rel.setId(UuidUtil.generate());
           rel.setUserId(userId);
           rel.setRoleId(role.getId());
            sysUserRoleRelMapper.insert(rel);
            log.info("✅ 成功为用户 {} 分配角色：{} (ID: {})", userId, roleCode, role.getId());
        } else {
            log.error("❌ 未找到角色：{}，请先在数据库中初始化角色数据！", roleCode);
        }
    }
    
    /**
     * 检查用户是否拥有指定角色
     * @param userId 用户 ID
     * @param roleCode 角色编码
     * @return 是否拥有该角色
     */
    private boolean checkUserRole(String userId, String roleCode) {
        LambdaQueryWrapper<SysUserRoleRelEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUserRoleRelEntity::getUserId, userId);
        List<SysUserRoleRelEntity> userRoles = sysUserRoleRelMapper.selectList(queryWrapper);
        
        for (SysUserRoleRelEntity userRole : userRoles) {
            SysRoleEntity role = sysRoleMapper.selectById(userRole.getRoleId());
            if (role != null && roleCode.equals(role.getRoleCode())) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * 强制为用户分配 ADMIN 角色
     * @param userId 用户 ID
     */
    private void forceAssignAdminRole(String userId) {
        LambdaQueryWrapper<SysRoleEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRoleEntity::getRoleCode, "ADMIN");
        SysRoleEntity adminRole = sysRoleMapper.selectOne(queryWrapper);
        
        if (adminRole != null) {
            // 先检查是否已经分配过
            LambdaQueryWrapper<SysUserRoleRelEntity> checkWrapper = new LambdaQueryWrapper<>();
            checkWrapper.eq(SysUserRoleRelEntity::getUserId, userId)
                       .eq(SysUserRoleRelEntity::getRoleId, adminRole.getId());
            Long count = sysUserRoleRelMapper.selectCount(checkWrapper);
            
            if (count == 0) {
                SysUserRoleRelEntity rel = new SysUserRoleRelEntity();
                rel.setId(UuidUtil.generate());
                rel.setUserId(userId);
                rel.setRoleId(adminRole.getId());
                sysUserRoleRelMapper.insert(rel);
                log.info("✅ 强制为用户 {} 分配 ADMIN 角色成功", userId);
            } else {
                log.warn("⚠️ 用户 {} 已经拥有 ADMIN 角色，无需重复分配", userId);
            }
        } else {
            log.error("❌ 数据库中不存在 ADMIN 角色，无法分配！");
        }
    }

    /**
     * 更新用户详情信息（包含昵称和头像）
     * 无论用户类型是什么，都会更新所有相关的表，确保数据一致性
     * 支持用户在不实名的情况下也可以更换头像
     *
     * @param userId 用户 ID
     * @param nickname 昵称
     * @param avatar 头像路径（可选）
     */
    /**
     * 更新用户信息（昵称、头像等）
     * 核心逻辑：
     * 1. 所有用户类型的头像都存储在 usr_register.avatar
     * 2. 实名用户的头像需要同步到 usr_realname.avatar
     * 3. 管理员的头像存储在 usr_admin.avatar
     * 
     * 🔥 重要：使用 updateWrapper 强制更新，绕过乐观锁和值变化检测
     */
    /**
     * 更新用户头像和昵称信息
     * 核心规则：
     * 1. 所有用户类型（注册用户、实名用户、管理员）的头像都存储在 sys_auth_index.avatar
     * 2. 昵称存储在对应的详情表（usr_register/usr_realname/usr_admin）
     */
    public void updateUserInfo(String userId, String nickname, String avatar) {
        log.info("🔧 updateUserInfo 被调用：userId={}, nickname={}, avatar={}", userId, nickname, avatar);
        
        // 🔥 关键修复：过滤掉无效的昵称（如 '-'、空字符串等）
        if (nickname != null && (nickname.trim().isEmpty() || "-".equals(nickname.trim()))) {
            log.warn("⚠️ 检测到无效昵称 '{}'，已将其设为 null，userId={}", nickname, userId);
            nickname = null;
        }
        
        // 🔥 重要调试：记录 avatar 的详细信息
        if (avatar == null) {
            log.error("❌❌❌ avatar 参数为 NULL！这是 register.avatar 无法更新的根本原因！userId={}", userId);
        } else if (avatar.trim().isEmpty()) {
            log.error("❌❌❌ avatar 参数为空字符串！userId={}", userId);
        } else {
            log.info("✅ avatar 参数已接收：{}", avatar);
        }
          
      SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
        if (user == null) {
          log.error("❌ 用户不存在：userId={}", userId);
          return;
        }
        
        log.info("👤 当前用户信息：id={}, userType={}, bizUserId={}", user.getId(), user.getUserType(), user.getBizUserId());
        
        // 直接使用前端传递的完整路径，不做处理
        String avatarPath = avatar;
        if (avatarPath != null && !avatarPath.trim().isEmpty()) {
            log.info("📷 使用完整头像路径：{}", avatarPath);
        } else {
            log.error("⛔⛔⛔ avatar 为 null 或空字符串，将不会更新头像字段！userId={}", userId);
        }
        
        // ==================== 【核心】第一步：更新 sys_auth_index 表的 avatar 字段 ====================
        // 🔥 所有用户类型的头像都存储在 sys_auth_index.avatar
        log.info("🔍 准备更新 sys_auth_index 表 avatar 字段：userId={}, avatarPath={}", userId, avatarPath);
        
        if (avatarPath != null || nickname != null) {
            log.info("✅ 满足更新条件：avatarPath={} , nickname={}", avatarPath, nickname);
            
            // 更新 sys_auth_index 表的 avatar 字段
            LambdaQueryWrapper<SysAuthIndexEntity> updateWrapper = new LambdaQueryWrapper<>();
            updateWrapper.eq(SysAuthIndexEntity::getId, userId);
                
            SysAuthIndexEntity updateAuth = new SysAuthIndexEntity();
            // 🔥 核心：更新 sys_auth_index.avatar 字段
            if (avatarPath != null && !avatarPath.trim().isEmpty()) {
                updateAuth.setAvatar(avatarPath);
                log.info("✏️ 强制设置 sys_auth_index.avatar：{}", avatarPath);
            } else {
                log.warn("⚠️ avatarPath 为 null 或空字符串，将不更新头像字段");
            }
            // 🔥 关键修复：不需要手动设置 version，MyBatis-Plus 乐观锁拦截器会自动处理
            int rows = sysAuthIndexMapper.update(updateAuth, updateWrapper);
            log.info("✅ 已强制更新 sys_auth_index 表 avatar：userId={}, 影响行数={}", userId, rows);
        } else {
            log.error("❌❌❌ avatar 和 nickname 都为 null，跳过更新！userId={}", userId);
        }
        
        // ==================== 第二步：根据用户类型同步昵称到其他表 ====================
        
        // 2.1 如果是管理员，同步更新 usr_admin 表的 adminName（不更新 avatar）
        if (user.getUserType() == UserTypeEnum.ADMIN) {
            log.info("👨‍💼 检测到管理员用户，开始同步 usr_admin 表 adminName");
            UsrAdminEntity admin = usrAdminMapper.selectById(user.getBizUserId());
            if (admin != null && nickname != null) {
                LambdaQueryWrapper<UsrAdminEntity> updateWrapper = new LambdaQueryWrapper<>();
                updateWrapper.eq(UsrAdminEntity::getId, user.getBizUserId());
                    
                UsrAdminEntity updateAdmin = new UsrAdminEntity();
                updateAdmin.setAdminName(nickname);
                log.info("✏️ 同步设置管理员 adminName：{}", nickname);
                // 🔥 关键修复：不需要手动设置 version，MyBatis-Plus 乐观锁拦截器会自动处理
                int rows = usrAdminMapper.update(updateAdmin, updateWrapper);
                log.info("✅ 已同步更新 usr_admin 表 adminName：userId={}, 影响行数={}", userId, rows);
            }
        } 
        // 2.2 如果是实名用户，同步更新 usr_realname 表的 nickname（不更新 avatar）
        else if (user.getUserType() == UserTypeEnum.REALNAME) {
            log.info("🆔 检测到实名用户，开始同步 usr_realname 表 nickname");
            UsrRealnameEntity realname = usrRealnameMapper.selectById(user.getBizUserId());
                
            if (realname != null && nickname != null) {
                LambdaQueryWrapper<UsrRealnameEntity> updateWrapper = new LambdaQueryWrapper<>();
                updateWrapper.eq(UsrRealnameEntity::getId, user.getBizUserId());
                    
                UsrRealnameEntity updateRealname = new UsrRealnameEntity();
                updateRealname.setNickname(nickname);
                log.info("✏️ 同步设置实名昵称：{}", nickname);
                // 🔥 关键修复：不需要手动设置 version，MyBatis-Plus 乐观锁拦截器会自动处理
                int rows = usrRealnameMapper.update(updateRealname, updateWrapper);
                log.info("✅ 已同步更新 usr_realname 表 nickname：userId={}, 影响行数={}", userId, rows);
            } else {
                log.warn("⚠️ 实名用户 {} 没有对应的 usr_realname 记录，可能还在待审核状态", userId);
            }
        }
        // 2.3 注册用户：只需要更新 sys_auth_index 表（第一步已完成）
        else if (user.getUserType() == UserTypeEnum.REGISTER) {
            log.info("📝 注册用户只需更新 sys_auth_index 表，无需同步其他表");
        }
            
        log.info("✅ 用户信息更新完成，头像存储位置：sys_auth_index.avatar，userId={}", userId);
    }

    /**
     * 更新当前用户个人信息（包含头像）
     */
   public void updateUserProfile(String userId, String nickname, String phone, String email, String avatar) {
       log.info("📥 调用 updateUserProfile: userId={}, nickname={}, phone={}, email={}, avatar={}", 
           userId, nickname, phone, email, avatar);
       
       SysAuthIndexEntity user = sysAuthIndexMapper.selectById(userId);
        if (user == null) {
            log.error("❌ 用户不存在：userId={}", userId);
            throw new RuntimeException("用户不存在");
        }

        // 🔥 核心修复：不再分别更新，而是将所有字段合并到一次 updateUserInfo 中更新
        // 避免多次 updateById 导致 version 冲突
        
        // 直接调用 updateUserInfo 统一处理 avatar 和昵称
        updateUserInfo(userId, nickname, avatar);
        
        // 🔥 关键修复：单独更新 phone 和 email，只有当字段非空时才更新，避免覆盖数据库中的有效数据
        if (phone != null && !phone.trim().isEmpty()) {
            user.setPhone(phone.trim());
        }
        if (email != null && !email.trim().isEmpty()) {
            user.setEmail(email.trim());
        }
        // 只有当 phone 或 email 有实际更新时才执行数据库更新
        if (phone != null && !phone.trim().isEmpty() || email != null && !email.trim().isEmpty()) {
            // 🔥 关键修复：不需要手动设置 version，MyBatis-Plus 乐观锁拦截器会自动处理
            int rows = sysAuthIndexMapper.updateById(user);
            log.info("✅ 已更新 sys_auth_index 表 phone/email：userId={}, 影响行数={}", userId, rows);
        } else {
            log.info("ℹ️ phone 和 email 均为空，跳过更新：userId={}", userId);
        }

        log.info("✅ 更新用户个人信息完成：{}", userId);
    }

    /**
     * 处理用户类型变更的联动逻辑
     * @param userId 用户认证 ID
     * @param bizUserId 业务用户 ID
     * @param originalUserType 原用户类型
     * @param newUserType 新用户类型
     */
    private void handleUserTypeChange(String userId, String bizUserId, 
                                      Integer originalUserType, Integer newUserType) {
        UserTypeEnum originalType = getUserTypeEnum(originalUserType);
        UserTypeEnum newType = getUserTypeEnum(newUserType);
        
        log.info("处理用户类型变更：用户 ID={}, 原类型={}, 新类型={}", userId, originalType, newType);
        
        // 1. 从注册用户/管理员 → 实名用户：检查是否有已通过的实名认证
        if ((originalType == UserTypeEnum.REGISTER || originalType == UserTypeEnum.ADMIN) 
            && newType == UserTypeEnum.REALNAME) {
            
            if (bizUserId != null) {
                // 检查该用户的实名认证状态
                UsrRealnameEntity realnameEntity = usrRealnameMapper.selectById(bizUserId);
                if (realnameEntity != null) {
                    if (realnameEntity.getCertificationStatus() != CertificationStatusEnum.APPROVED) {
                        throw new RuntimeException("该用户实名认证未通过，无法改为实名用户类型");
                    }
                    log.info("用户 {} 已有已通过的实名认证记录，允许改为实名用户类型", userId);
                } else {
                    throw new RuntimeException("未找到该用户的实名认证记录，无法改为实名用户类型");
                }
            } else {
                throw new RuntimeException("未找到该用户的实名认证记录，无法改为实名用户类型");
            }
        }
        
        // 2. 从实名用户 → 注册用户/管理员：警告提示（在日志中记录）
        if (originalType == UserTypeEnum.REALNAME 
            && (newType == UserTypeEnum.REGISTER || newType == UserTypeEnum.ADMIN)) {
            log.warn("警告：用户 {} 从实名用户改为{}，将失去实名认证相关权限", userId, newType.getDescription());
            // 这里可以添加额外的业务逻辑，比如禁用相关的实名功能
        }
        
        // 3. 其他类型的转换：直接允许
        log.info("用户类型变更完成：{} -> {}", originalType.getDescription(), newType.getDescription());
    }

    /**
     * 根据 value 获取 UserTypeEnum
     */
  private UserTypeEnum getUserTypeEnum(Integer value) {
        for (UserTypeEnum type : UserTypeEnum.values()) {
            if (type.getValue().equals(value)) {
              return type;
            }
        }
      return UserTypeEnum.UNKNOWN;
    }

    /**
     * 根据 value 获取 UserStatusEnum
     */
  private UserStatusEnum getStatusEnum(Integer value) {
        if (value == null) {
          return UserStatusEnum.NORMAL;
        }
        for (UserStatusEnum status : UserStatusEnum.values()) {
            if (status.getValue().equals(value)) {
              return status;
            }
        }
      return UserStatusEnum.NORMAL;
    }
}
