package com.sipanblog.sipanblogsystem;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity;
import com.sipanblog.sipanblogsystem.Enum.CertificationStatusEnum;
import com.sipanblog.sipanblogsystem.Enum.UserTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysAuthIndexMapper;
import com.sipanblog.sipanblogsystem.Mapper.UsrRealnameMapper;
import com.sipanblog.sipanblogsystem.Service.RealnameService;
import com.sipanblog.sipanblogsystem.Utils.AesUtil;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 实名认证数据测试工具
 * 用于验证身份证号是否 AES 加密存储
 */
@Slf4j
@Component
public class RealnameDataTester implements CommandLineRunner {

    @Autowired
    private AesUtil aesUtil;
    
    @Autowired
    private UsrRealnameMapper usrRealnameMapper;
    
    @Autowired
    private SysAuthIndexMapper sysAuthIndexMapper;

    @Override
    public void run(String... args) throws Exception {
        log.info("开始执行实名认证数据测试...");
        
        // 测试身份证号加密
        String idCard = "110101199001011234";
        String encrypted = aesUtil.encrypt(idCard);
        String decrypted = aesUtil.decrypt(encrypted);
        
        log.info("原始身份证号：{}", idCard);
        log.info("加密后：{}", encrypted);
        log.info("解密后：{}", decrypted);
        log.info("加密解密验证：{}", idCard.equals(decrypted) ? "成功" : "失败");
        
        // 创建测试用户和实名认证申请
       createTestRealnameApplication();
        
        log.info("实名认证数据测试完成");
    }
    
    /**
     * 创建测试实名认证申请
     */
    private void createTestRealnameApplication() {
        try {
            // 1. 创建认证索引
            String userId = UuidUtil.generate();
           SysAuthIndexEntity authIndex = new SysAuthIndexEntity();
            authIndex.setId(userId);
            authIndex.setUsername("test_realname_" + System.currentTimeMillis());
            authIndex.setEmail("test_realname@example.com");
            authIndex.setHashPassword("$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iDJfX1S4gO5G5qMDpC5sR4vK1jZC");
            authIndex.setUserType(UserTypeEnum.REALNAME);
            authIndex.setBizUserId(userId);
            authIndex.setStatus(com.sipanblog.sipanblogsystem.Enum.UserStatusEnum.NORMAL);
            sysAuthIndexMapper.insert(authIndex);
            
            // 2. 创建实名认证申请（使用加密的身份证号）
            String testIdCard = "110101199001011234";
            String encryptedIdCard = aesUtil.encrypt(testIdCard);
            
            UsrRealnameEntity realnameEntity = new UsrRealnameEntity();
            realnameEntity.setId(userId);
            realnameEntity.setNickname("测试用户张三");
            realnameEntity.setRealName("张三");
            realnameEntity.setIdCard(encryptedIdCard); // AES 加密存储
            realnameEntity.setPhone("13800138000");
            realnameEntity.setCertificationStatus(CertificationStatusEnum.PENDING);
            realnameEntity.setCreateTime(LocalDateTime.now());
            usrRealnameMapper.insert(realnameEntity);
            
            log.info("创建测试实名认证申请成功：userId={}, 加密身份证号={}", userId, encryptedIdCard);
            log.info("可以在数据库中查看 usr_realname 表，确认 id_card 字段是否为密文");
            
            // 3. 测试解密功能
            String decryptedIdCard = aesUtil.decrypt(encryptedIdCard);
            log.info("验证解密功能：解密结果={}, 是否匹配={}", decryptedIdCard, testIdCard.equals(decryptedIdCard));
            
        } catch (Exception e) {
            log.error("创建测试实名认证申请失败", e);
        }
    }
}
