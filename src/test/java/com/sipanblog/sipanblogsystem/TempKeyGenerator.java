package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Utils.RsaUtil;
import java.security.KeyPair;

/**
 * 临时工具：生成 RSA 密钥对
 */
public class TempKeyGenerator {
    public static void main(String[] args) {
        try {
            System.out.println("========== 开始生成 RSA 密钥对 ==========\n");
            
            KeyPair keyPair = RsaUtil.generateKeyPair();
            
            String publicKey = RsaUtil.formatPublicKey(keyPair.getPublic());
            String privateKey = RsaUtil.formatPrivateKey(keyPair.getPrivate());
            
            System.out.println("【前端公钥】（复制到 sipan-blog-frontend/src/utils/rsa.js）：");
            System.out.println(publicKey);
            System.out.println();
            
            System.out.println("【后端私钥】（复制到 application.properties）：");
            System.out.println(privateKey);
            System.out.println();
            
            System.out.println("========== 生成完成 ==========");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
