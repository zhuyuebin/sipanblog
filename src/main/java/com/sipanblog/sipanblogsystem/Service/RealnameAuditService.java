package com.sipanblog.sipanblogsystem.Service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRealnameMapper;
import com.sipanblog.sipanblogsystem.Utils.AesUtil;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 实名认证审核服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealnameAuditService {

    private final UsrRealnameMapper usrRealnameMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final AesUtil aesUtil;
    private final NotificationService notificationService;

    // 身份证号正则表达式（简化的 18 位）
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("^[1-9]\\d{5}(18|19|20)\\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}[0-9Xx]$");

    /**
     * 实名认证数据校验结果
     */
    @Data
  public static class ValidationResult {
        private boolean valid;
        private String message;
        private List<String> errors = new ArrayList<>();

      public static ValidationResult success() {
           ValidationResult result = new ValidationResult();
         result.setValid(true);
         result.setMessage("校验通过");
        return result;
        }

      public static ValidationResult fail(String message) {
           ValidationResult result = new ValidationResult();
         result.setValid(false);
         result.setMessage(message);
        return result;
        }
    }

    /**
     * 【本地代码大批量校验】自动校验实名认证数据（仅校验，不修改状态）
     * @param realnameId 实名认证 ID
     * @return 校验结果
     */
  public ValidationResult autoValidate(String realnameId) {
        UsrRealnameEntity realnameEntity = usrRealnameMapper.selectById(realnameId);
        if (realnameEntity == null) {
         return ValidationResult.fail("实名认证记录不存在");
        }

        List<String> errors = new ArrayList<>();

        try {
            // 1. 校验身份证号格式
            String idCard = aesUtil.decrypt(realnameEntity.getIdCard());
            if (!ID_CARD_PATTERN.matcher(idCard).matches()) {
                errors.add("身份证号格式不正确");
            }

            // 2. 校验手机号格式
            if (realnameEntity.getPhone() == null || !realnameEntity.getPhone().matches("^1[3-9]\\d{9}$")) {
                errors.add("手机号格式不正确");
            }

            // 3. 校验姓名长度
            if (realnameEntity.getRealName() == null || realnameEntity.getRealName().length() < 2) {
                errors.add("姓名长度至少为 2 个字符");
            }

            // 4. 校验身份证号与姓名是否匹配（简单规则：身份证号中的出生地与姓名拼音首字母）
            // TODO: 实际应用中可以调用第三方 API 进行实名核验

            // 5. 检查是否重复提交
            LambdaQueryWrapper<UsrRealnameEntity> queryWrapper = new LambdaQueryWrapper<>();
           queryWrapper.eq(UsrRealnameEntity::getRealName, realnameEntity.getRealName())
                      .eq(UsrRealnameEntity::getIdCard, realnameEntity.getIdCard())
                      .ne(UsrRealnameEntity::getId, realnameEntity.getId());
            Long count = usrRealnameMapper.selectCount(queryWrapper);
            if (count > 0) {
                errors.add("该身份信息已被使用");
            }

        } catch (Exception e) {
            log.error("实名认证数据校验失败", e);
           errors.add("数据解密失败：" + e.getMessage());
        }

        if (!errors.isEmpty()) {
           ValidationResult result = ValidationResult.fail("自动校验未通过");
         result.setErrors(errors);
        return result;
        }

     return ValidationResult.success();
    }

    /**
     * 【审核员校验】人工审核实名认证
     * @param auditorId 审核员用户 ID
     * @param realnameId 实名认证 ID
     * @param approved 是否通过 (true-通过，false-拒绝)
     * @param reason 拒绝原因（如果不通过）
     */
    @Transactional(rollbackFor = Exception.class)
    public void manualAudit(String auditorId, String realnameId, boolean approved, String reason) {
        try {
            UsrRealnameEntity realnameEntity = usrRealnameMapper.selectById(realnameId);
            if (realnameEntity == null) {
                throw new RuntimeException("实名认证记录不存在");
            }

            // 检查当前状态（使用 value 比较而不是对象引用比较）
            Integer currentStatus = realnameEntity.getCertificationStatus() != null 
                ? realnameEntity.getCertificationStatus().getValue() : null;
            if (currentStatus == null || currentStatus != CertificationStatusEnum.PENDING.getValue()) {
                throw new RuntimeException("该申请已审核过，当前状态：" + currentStatus);
            }

            // 获取用户信息
            LambdaQueryWrapper<SysAuthIndexEntity> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(SysAuthIndexEntity::getBizUserId, realnameId);
            SysAuthIndexEntity user = sysAuthIndexMapper.selectOne(queryWrapper);
            if (user == null) {
                throw new RuntimeException("用户不存在，bizUserId: " + realnameId);
            }

            if (approved) {
                // 审核通过
                realnameEntity.setCertificationStatus(CertificationStatusEnum.APPROVED);
                realnameEntity.setCertificationTime(LocalDateTime.now());
                
                // 🔥 关键修复：先保存当前用户的头像（从 sys_auth_index 获取）
                String currentAvatar = user.getAvatar();
                log.info("📷 审核通过前，用户 {} 的头像：{}", user.getId(), currentAvatar);
                
                // 更新用户类型为实名用户
                user.setUserType(UserTypeEnum.REALNAME);
                sysAuthIndexMapper.updateById(user);
                
                // 🔥 重要：确保头像数据不会丢失
                if (currentAvatar != null && !currentAvatar.trim().isEmpty()) {
                    // 重新查询用户对象，确保 avatar 字段被保留
                    SysAuthIndexEntity updatedUser = sysAuthIndexMapper.selectById(user.getId());
                    if (updatedUser != null && (updatedUser.getAvatar() == null || updatedUser.getAvatar().trim().isEmpty())) {
                        log.warn("⚠️ 检测到头像丢失，正在恢复：userId={}, avatar={}", user.getId(), currentAvatar);
                        updatedUser.setAvatar(currentAvatar);
                        sysAuthIndexMapper.updateById(updatedUser);
                    }
                }

                // 发送审核通过通知（通知失败不影响审核结果）
                try {
                    notificationService.sendAuditNotification(
                        user.getId(),
                        "实名认证已通过",
                        "您的实名认证申请已通过审核，现在您可以发布博客文章了。",
                        "realname_audit",
                        realnameId
                    );
                } catch (Exception e) {
                    log.error("发送审核通过通知失败，但不影响审核结果", e);
                }

                log.info("审核员 {} 通过了用户 {} 的实名认证申请", auditorId, user.getId());
            } else {
                // 审核拒绝
                realnameEntity.setCertificationStatus(CertificationStatusEnum.REJECTED);
                
                // 发送审核拒绝通知（通知失败不影响审核结果）
                try {
                    notificationService.sendAuditNotification(
                        user.getId(),
                        "实名认证未通过",
                        "您的实名认证申请未通过审核，原因：" + (reason != null ? reason : "资料填写有误"),
                        "realname_audit",
                        realnameId
                    );
                } catch (Exception e) {
                    log.error("发送审核拒绝通知失败，但不影响审核结果", e);
                }

                log.info("审核员 {} 拒绝了用户 {} 的实名认证申请，原因：{}", auditorId, user.getId(), reason);
            }

            usrRealnameMapper.updateById(realnameEntity);
            log.info("实名认证审核成功：realnameId={}, approved={}, auditorId={}", realnameId, approved, auditorId);
            
        } catch (Exception e) {
            log.error("实名认证审核失败：realnameId={}, approved={}, auditorId={}, error={}", 
                     realnameId, approved, auditorId, e.getMessage(), e);
            throw new RuntimeException("审核失败：" + e.getMessage(), e);
        }
    }

    /**
     * 批量自动校验待审核的实名认证申请（仅校验，不修改状态）
     * @return 校验结果统计
     */
  public BatchAuditResult batchAutoValidate() {
        BatchAuditResult result = new BatchAuditResult();
  
        // 查询所有待审核的申请
        LambdaQueryWrapper<UsrRealnameEntity> queryWrapper = new LambdaQueryWrapper<>();
       queryWrapper.eq(UsrRealnameEntity::getCertificationStatus, CertificationStatusEnum.PENDING);
        List<UsrRealnameEntity> pendingList = usrRealnameMapper.selectList(queryWrapper);
  
        for (UsrRealnameEntity realnameEntity : pendingList) {
          result.total++;
            try {
               ValidationResult validateResult = autoValidate(realnameEntity.getId());
                if (validateResult.isValid()) {
                  result.passed++;
                    // 自动校验通过的，标记为建议通过（但不修改状态，等待人工确认）
                    log.info("实名认证 {} 自动校验通过，建议通过，等待人工确认", realnameEntity.getId());
                } else {
                  result.failed++;
                    // 自动校验不通过的，标记为建议拒绝（但不修改状态，等待人工确认）
                    log.info("实名认证 {} 自动校验失败，建议拒绝：{}", realnameEntity.getId(), validateResult.getErrors());
                }
            } catch (Exception e) {
              result.failed++;
                log.error("实名认证 {} 自动校验异常", realnameEntity.getId(), e);
            }
        }
  
        log.info("批量自动校验完成：总计{}, 建议通过{}, 建议拒绝{}", result.total, result.passed, result.failed);
     return result;
    }
  
    /**
     * 批量审核（管理员手动操作）
     * @param auditorId 审核员用户 ID
     * @param realnameIds 实名认证 ID 列表
     * @param approved 是否通过
     * @param reason 拒绝原因（可选）
     * @return 审核结果统计
     */
  public BatchAuditResult batchManualAudit(String auditorId, List<String> realnameIds, 
                                            boolean approved, String reason) {
        BatchAuditResult result = new BatchAuditResult();
          
        for (String realnameId : realnameIds) {
          result.total++;
            try {
               manualAudit(auditorId, realnameId, approved, reason);
                if (approved) {
                  result.passed++;
                } else {
                  result.failed++;
                }
            } catch (Exception e) {
              result.failed++;
                log.error("批量审核实名认证 {} 失败", realnameId, e);
            }
        }
          
        log.info("批量审核完成：总计{}, 通过{}, 失败{}", result.total, result.passed, result.failed);
       return result;
    }

    /**
     * 批量审核结果
     */
    @Data
  public static class BatchAuditResult {
        private int total = 0;
        private int passed = 0;
        private int failed = 0;
    }
}
