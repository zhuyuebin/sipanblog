package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Config.FileUploadConfig;
import com.sipanblog.sipanblogsystem.DTO.AdminUserCreateRequestDTO;
import com.sipanblog.sipanblogsystem.DTO.PasswordChangeRequestDTO;
import com.sipanblog.sipanblogsystem.DTO.ResetPasswordRequestDTO;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.DTO.UserInfoDTO;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrAdminEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRegisterEntity;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import com.sipanblog.sipanblogsystem.Service.PermissionService;
import com.sipanblog.sipanblogsystem.Service.UserService;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/user")
@RequiredArgsConstructor
public class UserController {

        // 添加头像上传相关字段
    @Autowired
    private FileUploadConfig fileUploadConfig;

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final PermissionService permissionService;

    /**
     * 创建用户
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<String> createUser(@Valid @RequestBody AdminUserCreateRequestDTO requestDTO) {
        String userId = userService.createUser(requestDTO);
      return ResponseDTO.success("用户创建成功，默认密码为 123456，请通知用户首次登录后修改密码", userId);
    }

    /**
     * 分页查询用户列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Page<com.sipanblog.sipanblogsystem.DTO.UserResponseDTO>> listUsers(

            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer userType,
            @RequestParam(required = false) String keyword) {
        
        Page<com.sipanblog.sipanblogsystem.DTO.UserResponseDTO> result = userService.listUsers(pageNum, pageSize, userType, keyword);
      return ResponseDTO.success(result);
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<SysAuthIndexEntity> getUser(@PathVariable String userId) {
      SysAuthIndexEntity user = userService.getUserById(userId);
      return ResponseDTO.success(user);
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Void> updateUser(
            @PathVariable String userId,
            @RequestBody AdminUserCreateRequestDTO requestDTO) {
        
        userService.updateUser(userId, requestDTO);
      return ResponseDTO.success("用户信息更新成功", null);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Void> deleteUser(@PathVariable String userId) {
        userService.deleteUser(userId);
      return ResponseDTO.success("删除成功", null);
    }

    /**
     * 重置用户密码
     */
    @PostMapping("/{userId}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<Void> resetPassword(
            @PathVariable String userId,
            @RequestBody(required = false) ResetPasswordRequestDTO requestDTO) {
        
        String newPassword;
        if (requestDTO != null && requestDTO.getNewPassword() != null && !requestDTO.getNewPassword().trim().isEmpty()) {
            // 使用管理员设置的新密码
            newPassword = requestDTO.getNewPassword();
        } else {
            // 如果没有传递新密码，使用默认密码
            newPassword = "123456";
        }
        
        userService.resetPassword(userId, newPassword);
        
        if (requestDTO != null && requestDTO.getNewPassword() != null) {
          return ResponseDTO.success("密码已重置，请通知用户使用新密码登录", null);
        } else {
          return ResponseDTO.success("密码已重置为 123456，请通知用户登录后修改密码", null);
        }
    }

    /**
     * 修改密码（用户自己修改）
     */
    @PostMapping("/change-password")
  public ResponseDTO<Void> changePassword(
            @RequestHeader("Authorization") String token,
            @Valid @RequestBody PasswordChangeRequestDTO requestDTO) {
        
        // 从 Token 中解析用户 ID（需要从 SecurityContext 获取）
        // 这里简化处理，实际应该从 Token 中解析
        String userId = getUserIdFromToken(token);
        
        // 验证新密码是否一致
        if (!requestDTO.getNewPassword().equals(requestDTO.getConfirmPassword())) {
          return ResponseDTO.error("两次输入的新密码不一致");
        }
        
        userService.changePassword(userId, requestDTO.getOldPassword(), requestDTO.getNewPassword());
      return ResponseDTO.success("密码修改成功", null);
    }

    /**
     * 检查是否需要修改密码
     */
    @GetMapping("/need-change-password")
  public ResponseDTO<Boolean> needChangePassword(@RequestHeader("Authorization") String token) {
        String userId = getUserIdFromToken(token);
       boolean needChange = userService.needChangePassword(userId);
      return ResponseDTO.success(needChange);
    }

    /**
     * 更新当前用户信息（包含头像）
     */
    @PutMapping("/profile")
  public ResponseDTO<Void> updateProfile(
           @RequestHeader("Authorization") String token,
           @RequestBody(required = false) com.sipanblog.sipanblogsystem.DTO.UserProfileUpdateDTO profileUpdateDTO) {
        
        log.error("🚨🚨🚨 ========== /profile 接口被调用！ ========== 🚨🚨🚨");
        log.error("🔑 Token: {}", token != null ? "有值" : "null");
        
        String userId = getUserIdFromToken(token);
        log.info("🆔 从 Token 解析的 userId: {}", userId);
        log.info("📝 收到更新用户信息请求：userId={}", userId);
        log.info("📦 请求数据：nickname={}, phone={}, email={}, avatar={}", 
            profileUpdateDTO != null ? profileUpdateDTO.getNickname() : "null",
            profileUpdateDTO != null ? profileUpdateDTO.getPhone() : "null",
            profileUpdateDTO != null ? profileUpdateDTO.getEmail() : "null",
            profileUpdateDTO != null ? profileUpdateDTO.getAvatar() : "null");
        
        // 获取当前用户信息
      SysAuthIndexEntity user = userService.getUserById(userId);
       if (user == null) {
        log.error("❌ 用户不存在：userId={}", userId);
        return ResponseDTO.error(404, "用户不存在");
        }
        
        // 更新用户信息
        String nickname = profileUpdateDTO != null ? profileUpdateDTO.getNickname() : null;
        String phone = profileUpdateDTO != null ? profileUpdateDTO.getPhone() : null;
        String email = profileUpdateDTO != null ? profileUpdateDTO.getEmail() : null;
        String avatar = profileUpdateDTO != null ? profileUpdateDTO.getAvatar() : null;
        
        log.info("⚙️ 准备调用 userService.updateUserProfile...");
        userService.updateUserProfile(userId, nickname, phone, email, avatar);
        log.info("✅ 个人信息更新成功：userId={}", userId);
     return ResponseDTO.success("个人信息更新成功", null);
    }

    /**
     * 获取当前登录用户信息 (包含角色、权限和头像)
     * 核心逻辑：所有用户类型的头像都从 sys_auth_index.avatar 获取
     */
    @GetMapping("/current")
    public ResponseDTO<UserInfoDTO> getCurrentUser(@RequestHeader("Authorization") String token) {
        try {
            String userId = getUserIdFromToken(token);
            SysAuthIndexEntity user = userService.getUserById(userId);
            if (user == null) {
                return ResponseDTO.error(404, "用户不存在");
            }
                    
            // 构建完整的用户信息 DTO(包含角色和权限)
            UserInfoDTO userInfoDTO = new UserInfoDTO();
            userInfoDTO.setUserId(user.getId());
            userInfoDTO.setUsername(user.getUsername());
            userInfoDTO.setUserType(user.getUserType().getValue());
                    
            // 【核心】所有用户类型都优先从 sys_auth_index 获取头像
            SysAuthIndexEntity authIndex = userService.getUserById(userId);
            if (authIndex != null && authIndex.getAvatar() != null && !authIndex.getAvatar().trim().isEmpty()) {
                // 根据配置决定返回相对路径还是完整 URL
                String avatarUrl = buildFileUrl(authIndex.getAvatar());
                userInfoDTO.setAvatar(avatarUrl);
                log.info("📷 用户 {} 的头像原始路径：{}, 构建后的 URL: {}", userId, authIndex.getAvatar(), avatarUrl);
            } else {
                // 🔥 关键修复：如果用户没有设置头像，不设置 avatar 字段，让前端使用默认头像
                log.info("⚠️ 用户 {} 没有设置头像，前端将使用默认头像", userId);
                // 不设置 userInfoDTO.setAvatar()，保持为 null
            }
            
            // 从对应的详情表获取昵称、邮箱、手机号等信息
            log.info("🔍 当前用户类型 userType: {} (ADMIN={}, REALNAME={})", 
                user.getUserType(), UserTypeEnum.ADMIN, UserTypeEnum.REALNAME);
            log.info("🔑 bizUserId: {}", user.getBizUserId());
            
            if (user.getUserType() == UserTypeEnum.ADMIN) {
                // 管理员从 usr_admin 获取
                UsrAdminEntity admin = userService.getAdminDetail(user.getBizUserId());
                if (admin != null) {
                    log.info("📋 usr_admin 表查询结果：bizUserId={}, adminName={}", 
                        user.getBizUserId(), admin.getAdminName());
                    userInfoDTO.setNickname(admin.getAdminName());
                    // 管理员的邮箱和手机号从 sys_auth_index 获取
                    userInfoDTO.setEmail(user.getEmail());
                    userInfoDTO.setPhone(user.getPhone());
                } else {
                    log.warn("⚠️ usr_admin 表中未找到管理员信息，bizUserId={}", user.getBizUserId());
                }
            } else if (user.getUserType() == UserTypeEnum.REALNAME) {
                // 🔥 实名用户从 usr_realname 表获取
                log.info("🔍 开始从 usr_realname 查询，bizUserId={}", user.getBizUserId());
                UsrRealnameEntity realname = userService.getRealnameDetail(user.getBizUserId());
                log.info("📋 usr_realname 表查询结果：bizUserId={}, realname={}", 
                    user.getBizUserId(), realname != null ? "找到数据" : "null");
                if (realname != null) {
                    log.info("✅ realname 对象详情：nickname={}, email={}, phone={}", 
                        realname.getNickname(), realname.getEmail(), realname.getPhone());
                    userInfoDTO.setNickname(realname.getNickname());
                    // 实名用户的邮箱和手机号优先从 usr_realname 获取
                    if (realname.getEmail() != null && !realname.getEmail().trim().isEmpty()) {
                        userInfoDTO.setEmail(realname.getEmail());
                    } else {
                        // 如果 usr_realname 中没有，则从 sys_auth_index 获取
                        userInfoDTO.setEmail(user.getEmail());
                    }
                    if (realname.getPhone() != null && !realname.getPhone().trim().isEmpty()) {
                        userInfoDTO.setPhone(realname.getPhone());
                    } else {
                        // 如果 usr_realname 中没有，则从 sys_auth_index 获取
                        userInfoDTO.setPhone(user.getPhone());
                    }
                    log.info("✅ 已设置昵称、邮箱、手机号到 UserInfoDTO: nickname={}, email={}, phone={}", 
                        userInfoDTO.getNickname(), userInfoDTO.getEmail(), userInfoDTO.getPhone());
                } else {
                    log.error("❌ usr_realname 表中未找到用户信息，bizUserId={}", user.getBizUserId());
                    log.error("💡 请检查：1. biz_user_id 是否正确 2. usr_realname 表是否有对应数据");
                    // 兜底：尝试从 usr_register 获取
                    UsrRegisterEntity register = userService.getRegisterDetail(user.getBizUserId());
                    if (register != null) {
                        log.warn("⚠️ 从 usr_register 表中找到数据作为兜底");
                        userInfoDTO.setNickname(register.getNickname());
                        userInfoDTO.setEmail(register.getEmail());
                        userInfoDTO.setPhone(register.getPhone());
                    }
                }
            } else {
                // 注册用户从 usr_register 获取
                log.info("🔍 开始从 usr_register 查询，bizUserId={}", user.getBizUserId());
                UsrRegisterEntity register = userService.getRegisterDetail(user.getBizUserId());
                log.info("📋 usr_register 表查询结果：bizUserId={}, register={}", 
                    user.getBizUserId(), register != null ? "找到数据" : "null");
                if (register != null) {
                    log.info("✅ register 对象详情：nickname={}, email={}, phone={}", 
                        register.getNickname(), register.getEmail(), register.getPhone());
                    userInfoDTO.setNickname(register.getNickname());
                    userInfoDTO.setEmail(register.getEmail());
                    userInfoDTO.setPhone(register.getPhone());
                    log.info("✅ 已设置昵称、邮箱、手机号到 UserInfoDTO: nickname={}, email={}, phone={}", 
                        register.getNickname(), register.getEmail(), register.getPhone());
                } else {
                    log.error("❌ usr_register 表中未找到用户信息，bizUserId={}", user.getBizUserId());
                    log.error("💡 请检查：1. biz_user_id 是否正确 2. usr_register 表是否有对应数据");
                }
            }
                
            // 根据不同用户类型设置额外信息
            if (user.getUserType() == UserTypeEnum.ADMIN) {
                // 管理员默认已实名认证
                userInfoDTO.setRealnameStatus(CertificationStatusEnum.APPROVED.getValue());
            } else if (user.getUserType() == UserTypeEnum.REALNAME) {
                // 实名用户查询实名认证状态
                UsrRealnameEntity realname = userService.getRealnameDetail(user.getBizUserId());
                if (realname != null && realname.getCertificationStatus() != null) {
                    userInfoDTO.setRealnameStatus(realname.getCertificationStatus().getValue());
                }
            } else {
                // 注册用户查询是否有待审核或已拒绝的实名认证记录
                UsrRealnameEntity pendingRealname = userService.getRealnameDetail(user.getBizUserId());
                if (pendingRealname != null && pendingRealname.getCertificationStatus() != null) {
                    userInfoDTO.setRealnameStatus(pendingRealname.getCertificationStatus().getValue());
                }
            }
                
            // 格式化创建时间
            if (user.getCreateTime() != null) {
                userInfoDTO.setCreateTime(user.getCreateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
                
            // 查询用户角色和权限
            List<String> roles = permissionService.getUserRoles(userId);
            List<String> permissions = permissionService.getUserPermissions(userId);
                
            userInfoDTO.setRoles(roles != null ? roles : new ArrayList<>());
            userInfoDTO.setPermissions(permissions != null ? permissions : new ArrayList<>());
                
            return ResponseDTO.success(userInfoDTO);
        } catch (Exception e) {
            log.error("获取当前用户信息失败", e);
            return ResponseDTO.error("获取用户信息失败：" + e.getMessage());
        }
    }

    /**
     * 从 Token 中获取用户 ID
     */
  private String getUserIdFromToken(String token) {
        // 去掉 Bearer 前缀
       if (token.startsWith("Bearer")) {
            token = token.substring(7);
        }
     return jwtUtil.getUserIdFromToken(token);
    }

    /**
     * 构建完整的文件访问 URL
     * 根据配置决定返回相对路径还是完整 URL
     * 
     * @param filePath 文件相对路径，如：avatar/xxx.jpg 或 /default/avatar.png
     * @return 完整的访问 URL
     */
    private String buildFileUrl(String filePath) {
        log.debug("🔧 [buildFileUrl] 输入的 filePath: {}", filePath);
        
        // 如果已经是完整 URL，直接返回
        if (filePath != null && (filePath.startsWith("http://") || filePath.startsWith("https://"))) {
            log.debug("✅ [buildFileUrl] 已是完整 URL: {}", filePath);
            return filePath;
        }
        
        // 判断是否使用云存储
        if (fileUploadConfig.isUseCloudStorage()) {
            // 使用云存储域名
            String cloudDomain = fileUploadConfig.getCloudDomain();
            if (cloudDomain != null && !cloudDomain.isEmpty()) {
                // 移除路径开头的斜杠，避免拼接后出现双斜杠
                String relativePath = filePath.startsWith("/") ? filePath.substring(1) : filePath;
                String fullUrl = cloudDomain + "/" + relativePath;
                log.debug("✅ [buildFileUrl] 使用云存储：{}", fullUrl);
                return fullUrl;
            }
        }
        
        // 否则使用相对路径，由前端服务器处理
        String accessUrl = fileUploadConfig.getAccessUrl(); // /files/
        log.debug("🔧 [buildFileUrl] 使用本地存储，accessUrl: {}", accessUrl);
        
        // 关键修复：检查路径是否已经包含 /files 前缀
        if (filePath != null && filePath.startsWith("/files/")) {
            log.debug("✅ [buildFileUrl] 已包含 /files/ 前缀，直接返回：{}", filePath);
            return filePath;
        }
        
        // 不包含前缀，需要添加
        String result = accessUrl + (filePath.startsWith("/") ? filePath.substring(1) : filePath);
        log.debug("✅ [buildFileUrl] 添加前缀后的结果：{}", result);
        return result;
    }
}
