package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Entity.UsrRealnameEntity;
import com.sipanblog.sipanblogsystem.Mapper.UsrRealnameMapper;
import com.sipanblog.sipanblogsystem.Utils.AesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 实名认证数据加密修复工具
 * 用于将数据库中明文存储的身份证号重新加密
 */
@Slf4j
@Component
public class RealnameDataEncryptFixer implements CommandLineRunner {

    private final UsrRealnameMapper usrRealnameMapper;
    private final AesUtil aesUtil;

    public RealnameDataEncryptFixer(UsrRealnameMapper usrRealnameMapper, AesUtil aesUtil) {
        this.usrRealnameMapper = usrRealnameMapper;
        this.aesUtil = aesUtil;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("开始检查并修复实名认证数据加密...");

        // 查询所有实名认证数据
        List<UsrRealnameEntity> realnameList = usrRealnameMapper.selectList(null);
        
        if (realnameList.isEmpty()) {
            log.info("未找到实名认证数据，无需修复");
            return;
        }

        int fixedCount = 0;
        for (UsrRealnameEntity entity : realnameList) {
            try {
                String currentIdCard = entity.getIdCard();
                
                // 尝试解密，如果能解密说明已经是加密数据
                try {
                    String decrypted = aesUtil.decrypt(currentIdCard);
//                    log.info("记录 {} 的身份证号已是加密数据：{}", entity.getId(), decrypted);
                } catch (Exception e) {
                    // 解密失败，说明是明文数据，需要加密
//                    log.warn("记录 {} 的身份证号是明文数据，开始加密：{}", entity.getId(), currentIdCard);
                    
                    // 加密身份证号
                    String encryptedIdCard = aesUtil.encrypt(currentIdCard);
                    entity.setIdCard(encryptedIdCard);
                    
                    // 更新数据库
                    usrRealnameMapper.updateById(entity);
                    fixedCount++;
                    
                    log.info("记录 {} 的身份证号已加密完成", entity.getId());
                }
            } catch (Exception e) {
                log.error("处理记录 {} 失败", entity.getId(), e);
            }
        }

        log.info("实名认证数据加密修复完成！总计：{}条，修复：{}条", realnameList.size(), fixedCount);
    }
}
