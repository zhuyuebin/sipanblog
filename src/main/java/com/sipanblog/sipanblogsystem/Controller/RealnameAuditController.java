package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.DTO.RealnameResponseDTO;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRealnameMapper;
import com.sipanblog.sipanblogsystem.Service.RealnameAuditService;
import com.sipanblog.sipanblogsystem.Service.UserService;
import com.sipanblog.sipanblogsystem.Utils.AesUtil;
import com.sipanblog.sipanblogsystem.Utils.PasswordEncoderUtil;
import com.sipanblog.sipanblogsystem.Utils.RsaUtil;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

/**
 * 实名认证审核 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/realname")
@RequiredArgsConstructor
public class RealnameAuditController {

   private final RealnameAuditService realnameAuditService;
   private final UsrRealnameMapper usrRealnameMapper;
   private final SysAuthIndexMapper sysAuthIndexMapper;
   private final AesUtil aesUtil;
   private final UserService userService;
   private final RsaUtil rsaUtil;

    /**
     * 分页查询待审核的实名认证申请
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
   public ResponseDTO<Page<RealnameResponseDTO>> listPendingRealnames(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String realname,
            @RequestParam(required = false) String idCard,
            @RequestParam(required = false) Integer status) {
        
        Page<UsrRealnameEntity> page= new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<UsrRealnameEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 添加搜索条件
        if (status != null) {
            // 如果传入了状态参数，按传入的状态查询
            wrapper.eq(UsrRealnameEntity::getCertificationStatus, status);
        } else {
            // 默认查询待审核
            wrapper.eq(UsrRealnameEntity::getCertificationStatus, CertificationStatusEnum.PENDING);
        }
        
        // 【重要】显式设置只查询未删除的数据（MyBatis-Plus 会自动处理，但为了清晰起见显式声明）
        wrapper.eq(UsrRealnameEntity::getDeleted, 0);
        
        if (realname != null && !realname.trim().isEmpty()) {
            wrapper.like(UsrRealnameEntity::getRealName, realname.trim());
        }
        
        if (idCard != null && !idCard.trim().isEmpty()) {
            wrapper.like(UsrRealnameEntity::getIdCard, idCard.trim());
        }
        
        wrapper.orderByDesc(UsrRealnameEntity::getCreateTime);
        
        Page<UsrRealnameEntity> result = usrRealnameMapper.selectPage(page, wrapper);
        
        // 转换为 DTO 并进行脱敏处理
        Page<RealnameResponseDTO> dtoPage = new Page<>(pageNum, pageSize);
        List<RealnameResponseDTO> dtoList = new ArrayList<>();
        
        for (UsrRealnameEntity entity: result.getRecords()) {
            try {
                RealnameResponseDTO dto = convertToDTO(entity);
                dtoList.add(dto);
            } catch (Exception e) {
                log.error("转换实名认证 {} 信息失败", entity.getId(), e);
            }
        }
        
        dtoPage.setRecords(dtoList);
        dtoPage.setTotal(result.getTotal());
        dtoPage.setSize(result.getSize());
        dtoPage.setCurrent(result.getCurrent());
        
       return ResponseDTO.success(dtoPage);
    }

    /**
     * 查看完整的身份证号和手机号（需要密码验证）
     */
    @PostMapping("/{id}/view-full")
    @PreAuthorize("hasRole('ADMIN')")
   public ResponseDTO<Map<String, String>> viewFullInfo(
            @PathVariable String id,
            @AuthenticationPrincipal User principal,
            @Valid @RequestBody ViewFullRequestDTO requestDTO) {
        
        try {
            // 从 principal 的 password 字段获取 userId（JWT Filter 中将 userId 存储在 password 字段）
            String userId = principal.getPassword();
            SysAuthIndexEntity authIndex = userService.getUserById(userId);
            if (authIndex == null) {
                return ResponseDTO.error("用户不存在");
            }
            
            // 先尝试 RSA 解密密码（前端可能已加密）
            String rawPassword;
            try {
                log.info("接收到密码验证请求，密码长度：{}", requestDTO.getPassword().length());
                
                // 检查是否是 Base64 格式且长度较长（RSA 加密后的特征）
                // RSA 加密后的密码通常是较长的 Base64 字符串（200+ 字符）
                if (requestDTO.getPassword().length() > 200 && requestDTO.getPassword().matches("^[A-Za-z0-9+/=]+$")) {
                    log.info("检测到加密密码（长度：{}），开始 RSA 解密", requestDTO.getPassword().length());
                    rawPassword = rsaUtil.decrypt(requestDTO.getPassword());
                    log.info("RSA 解密成功，解密后长度：{}", rawPassword.length());
                } else {
                    // 直接使用原始密码（明文传输）
                    log.info("使用明文密码进行验证（长度：{}）", requestDTO.getPassword().length());
                    rawPassword = requestDTO.getPassword();
                }
            } catch (Exception e) {
                // RSA 解密失败，使用原始密码
                log.warn("RSA 解密失败，使用原始密码进行验证：{}", e.getMessage());
                rawPassword = requestDTO.getPassword();
            }
            
            // 验证密码（使用 BCrypt）
            boolean passwordMatches = PasswordEncoderUtil.matches(rawPassword, authIndex.getHashPassword());
            if (!passwordMatches) {
                log.warn("密码验证失败 - 原始密码长度：{}, 哈希值前缀：{}", 
                        rawPassword.length(), authIndex.getHashPassword().substring(0, 20));
                return ResponseDTO.error("密码错误，无法查看完整信息");
            }
            
            UsrRealnameEntity entity = usrRealnameMapper.selectById(id);
            if (entity == null) {
                return ResponseDTO.error("实名认证记录不存在");
            }
            
            Map<String, String> fullInfo = new HashMap<>();
            String fullIdCard = aesUtil.decrypt(entity.getIdCard());
            fullInfo.put("idCard", fullIdCard);
            fullInfo.put("phone", entity.getPhone());
            
            log.info("管理员 {} 查看了实名认证 {} 的完整信息", userId, id);
            return ResponseDTO.success(fullInfo);
        } catch (Exception e) {
            log.error("查看完整信息失败", e);
            return ResponseDTO.error("获取完整信息失败：" + e.getMessage());
        }
    }

    /**
     * 【所有登录用户可访问】查询所有已通过的实名认证（默认脱敏显示）
     */
    @GetMapping("/all-list")
    public ResponseDTO<Page<RealnameResponseDTO>> listAllRealnames(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String realname,
            @RequestParam(required = false) String idCard,
            @RequestParam(required = false) String phone) {
        
        Page<UsrRealnameEntity> page= new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<UsrRealnameEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 只查询已通过的实名认证
        wrapper.eq(UsrRealnameEntity::getCertificationStatus, CertificationStatusEnum.APPROVED);
        
        // 添加搜索条件
        if (realname != null && !realname.trim().isEmpty()) {
            wrapper.like(UsrRealnameEntity::getRealName, realname.trim());
        }
        
        if (idCard != null && !idCard.trim().isEmpty()) {
            wrapper.like(UsrRealnameEntity::getIdCard, idCard.trim());
        }
        
        if (phone != null && !phone.trim().isEmpty()) {
            wrapper.like(UsrRealnameEntity::getPhone, phone.trim());
        }
        
        wrapper.orderByDesc(UsrRealnameEntity::getCreateTime);
        
        Page<UsrRealnameEntity> result = usrRealnameMapper.selectPage(page, wrapper);
        
        // 转换为 DTO 并进行脱敏处理
        Page<RealnameResponseDTO> dtoPage = new Page<>(pageNum, pageSize);
        List<RealnameResponseDTO> dtoList = new ArrayList<>();
        
        for (UsrRealnameEntity entity: result.getRecords()) {
            try {
                RealnameResponseDTO dto = convertToDTO(entity);
                dtoList.add(dto);
            } catch (Exception e) {
                log.error("转换实名认证 {} 信息失败", entity.getId(), e);
            }
        }
        
        dtoPage.setRecords(dtoList);
        dtoPage.setTotal(result.getTotal());
        dtoPage.setSize(result.getSize());
        dtoPage.setCurrent(result.getCurrent());
        
        return ResponseDTO.success(dtoPage);
    }

    /**
     * 【所有登录用户可访问】查看完整的身份证号和手机号（需要密码验证）
     */
    @GetMapping("/{id}/full-info")
    public ResponseDTO<Map<String, String>> getFullInfo(
            @PathVariable String id,
            @AuthenticationPrincipal User principal,
            @RequestParam(required = false) String password) {
        
        try {
            String userId = principal.getPassword();
            SysAuthIndexEntity authIndex = userService.getUserById(userId);
            if (authIndex == null) {
                return ResponseDTO.error("用户不存在");
            }
            
            // 如果传入了密码参数，进行密码验证
            if (password != null && !password.trim().isEmpty()) {
                log.info("接收到密码验证请求，密码长度：{}", password.length());
                
                // 先尝试 RSA 解密密码（前端可能已加密）
                String rawPassword;
                try {
                    // 检查是否是 Base64 格式且长度较长（RSA 加密后的特征）
                    // RSA 加密后的密码通常是较长的 Base64 字符串（200+ 字符）
                    if (password.length() > 200 && password.matches("^[A-Za-z0-9+/=]+$")) {
                        log.info("检测到加密密码（长度：{}），开始 RSA 解密", password.length());
                        rawPassword = rsaUtil.decrypt(password);
                        log.info("RSA 解密成功，解密后长度：{}", rawPassword.length());
                    } else {
                        // 直接使用原始密码（明文传输）
                        log.info("使用明文密码进行验证（长度：{}）", password.length());
                        rawPassword = password;
                    }
                } catch (Exception e) {
                    // RSA 解密失败，使用原始密码
                    log.warn("RSA 解密失败，使用原始密码进行验证：{}", e.getMessage());
                    rawPassword = password;
                }
                
                // 验证密码（使用 BCrypt）
                boolean passwordMatches = PasswordEncoderUtil.matches(rawPassword, authIndex.getHashPassword());
                if (!passwordMatches) {
                    log.warn("密码验证失败 - 原始密码长度：{}, 哈希值前缀：{}", 
                            rawPassword.length(), authIndex.getHashPassword().substring(0, 20));
                    return ResponseDTO.error("密码错误，无法查看完整信息");
                }
            } else {
                // 如果没有传入密码，返回错误提示
                return ResponseDTO.error("需要提供密码才能查看完整信息");
            }
            
            UsrRealnameEntity entity = usrRealnameMapper.selectById(id);
            if (entity == null) {
                return ResponseDTO.error("实名认证记录不存在");
            }
            
            Map<String, String> fullInfo = new HashMap<>();
            String fullIdCard = aesUtil.decrypt(entity.getIdCard());
            fullInfo.put("idCard", fullIdCard);
            fullInfo.put("phone", entity.getPhone());
            fullInfo.put("realName", entity.getRealName());
            
            log.info("用户 {} 查看了实名认证 {} 的完整信息", userId, id);
            return ResponseDTO.success(fullInfo);
        } catch (Exception e) {
            log.error("查看完整信息失败", e);
            return ResponseDTO.error("获取完整信息失败：" + e.getMessage());
        }
    }

    /**
     * 将实体转换为 DTO
     */
    private RealnameResponseDTO convertToDTO(UsrRealnameEntity entity) throws Exception {
        RealnameResponseDTO dto = new RealnameResponseDTO();
        dto.setId(entity.getId());
        dto.setNickname(entity.getNickname());
        // 注意：头像已从 usr_realname 表移除，不再返回 avatar 字段
        // dto.setAvatar(entity.getAvatar());
        dto.setEmail(entity.getEmail());
        dto.setPhone(maskPhone(entity.getPhone()));
        dto.setRealName(entity.getRealName());
        
        // 解密身份证号并脱敏
        String decryptedIdCard = aesUtil.decrypt(entity.getIdCard());
        dto.setIdCard(maskIdCard(decryptedIdCard));
        
        // 设置状态值和状态文本
        if (entity.getCertificationStatus() != null) {
            dto.setCertificationStatus(entity.getCertificationStatus().getValue());
            dto.setCertificationStatusText(getStatusText(entity.getCertificationStatus().getValue()));
        }
        
        dto.setCertificationTime(entity.getCertificationTime());
        dto.setBio(entity.getBio());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        
        return dto;
    }
    
    /**
     * 获取状态文本
     */
    private String getStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        switch (status) {
            case 0:
                return "待审核";
            case 1:
                return "已通过";
            case 2:
                return "已拒绝";
            default:
                return "未知";
        }
    }

    /**
     * 身份证号脱敏
     */
   private String maskIdCard(String idCard) {
        if (idCard == null || idCard.length() < 7) {
            return idCard;
        }
        return idCard.substring(0, 3) + "********" + idCard.substring(idCard.length() - 4);
    }

    /**
     * 手机号脱敏
     */
   private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    /**
     * 【本地代码大批量校验】批量自动校验待审核申请
     */
    @PostMapping("/batch-auto-validate")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<RealnameAuditService.BatchAuditResult> batchAutoValidate() {
       RealnameAuditService.BatchAuditResult result = realnameAuditService.batchAutoValidate();
    return ResponseDTO.success("批量校验完成", result);
    }

    /**
     * 单条自动校验
     */
    @GetMapping("/{id}/auto-validate")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<RealnameAuditService.ValidationResult> autoValidate(@PathVariable String id) {
       RealnameAuditService.ValidationResult result = realnameAuditService.autoValidate(id);
    return ResponseDTO.success(result);
    }

    /**
     * 【审核员校验】人工审核
     */
    @PostMapping("/{id}/audit")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Void> manualAudit(
            @PathVariable String id,
            @AuthenticationPrincipal User principal,
            @Valid @RequestBody AuditRequestDTO requestDTO) {
        
        log.info("收到实名认证审核请求：id={}, approved={}, auditorId={}", 
                id, requestDTO.getApproved(), principal.getPassword());
        
        try {
            String auditorId = principal.getPassword();
            realnameAuditService.manualAudit(
                auditorId,
                id,
                requestDTO.getApproved(),
                requestDTO.getReason()
            );

            String message = requestDTO.getApproved() ? "审核通过" : "审核拒绝";
            log.info("实名认证审核成功：id={}, message={}", id, message);
            return ResponseDTO.success(message, null);
        } catch (Exception e) {
            log.error("实名认证审核失败：id={}, error={}, type={}", 
                     id, e.getMessage(), e.getClass().getName(), e);
            throw e; // 重新抛出异常，让全局异常处理器捕获并记录详细日志
        }
    }

    /**
     * 批量审核（管理员手动操作）
     */
    @PostMapping("/batch-audit")
    @PreAuthorize("hasRole('ADMIN')")
  public ResponseDTO<RealnameAuditService.BatchAuditResult> batchManualAudit(
            @AuthenticationPrincipal User principal,
            @Valid @RequestBody BatchAuditRequestDTO requestDTO) {
        
        String auditorId = principal.getPassword();
       RealnameAuditService.BatchAuditResult result = realnameAuditService.batchManualAudit(
           auditorId,
           requestDTO.getRealnameIds(),
           requestDTO.getApproved(),
           requestDTO.getReason()
       );
       
       return ResponseDTO.success("批量审核完成", result);
    }

    /**
     * 查看完整信息请求 DTO
     */
    @Data
  public static class ViewFullRequestDTO {
        
        @NotBlank(message = "密码不能为空")
       private String password;
    }

    /**
     * 审核请求 DTO
     */
    @Data
  public static class AuditRequestDTO {
        
        @NotNull(message = "是否通过不能为空")
       private Boolean approved;

       private String reason;
    }

    /**
     * 批量审核请求 DTO
     */
    @Data
  public static class BatchAuditRequestDTO {
        
        @NotNull(message = "实名认证 ID 列表不能为空")
       private List<String> realnameIds;

        @NotNull(message = "是否通过不能为空")
       private Boolean approved;

       private String reason;
    }
}
