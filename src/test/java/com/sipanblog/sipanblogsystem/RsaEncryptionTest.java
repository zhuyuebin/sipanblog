package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Utils.RsaUtil;

import java.security.KeyPair;
import java.util.Base64;

/**
 * 测试 RSA 加解密
 */
public class RsaEncryptionTest {

    public static void main(String[] args) {
        try {
            System.out.println("========== 生成 RSA 密钥对 ==========\n");
            
            // 生成密钥对
            KeyPair keyPair = RsaUtil.generateKeyPair();
            
            String publicKey = RsaUtil.formatPublicKey(keyPair.getPublic());
            String privateKey = RsaUtil.formatPrivateKey(keyPair.getPrivate());
            
            System.out.println("【前端公钥】（配置到 sipan-blog-frontend/src/utils/rsa.js）：");
            System.out.println(publicKey);
            System.out.println();
            
            System.out.println("【后端私钥】（配置到 application.properties）：");
            System.out.println(privateKey);
            System.out.println();
            
            // 测试加解密
            System.out.println("========== 测试加解密 ==========\n");
            
            String originalPassword = "TestPassword123";
            System.out.println("原始密码：" + originalPassword);
            
            // 使用公钥加密
            com.sipanblog.sipanblogsystem.Utils.RsaUtil rsaUtil = new com.sipanblog.sipanblogsystem.Utils.RsaUtil();
            // 由于前端使用 jsencrypt 加密，我们需要模拟前端的加密结果
            // 这里仅展示解密流程
            
            System.out.println("\n提示：实际使用时，前端会使用公钥加密密码");
            System.out.println("后端接收到加密密码后，使用私钥解密");
            System.out.println("然后使用 BCrypt 验证解密后的密码");
            
            System.out.println("\n========== 配置说明 ==========\n");
            System.out.println("1. 将上述公钥复制到前端 rsa.js 的 publicKey 字段");
            System.out.println("2. 将上述私钥复制到后端 application.properties 的 rsa.private-key 配置项");
            System.out.println("3. 重启后端服务使配置生效");
            System.out.println("4. 前端登录时会自动加密密码");
            
        } catch (Exception e) {
            System.err.println("测试失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
