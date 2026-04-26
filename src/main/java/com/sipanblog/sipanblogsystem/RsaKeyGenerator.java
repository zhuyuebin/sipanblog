package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Utils.RsaUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.security.KeyPair;

/**
 * RSA 密钥对生成工具（仅用于首次启动时生成密钥）
 * 运行后会输出公钥和私钥到控制台
 */
@Component
public class RsaKeyGenerator implements CommandLineRunner {

    @Override
    public void run(String... args) throws Exception {
        // 生成 RSA 密钥对
        KeyPair keyPair = RsaUtil.generateKeyPair();
        
        String publicKey = RsaUtil.formatPublicKey(keyPair.getPublic());
        String privateKey = RsaUtil.formatPrivateKey(keyPair.getPrivate());
        
        System.out.println("\n");
        System.out.println("============================================================");
        System.out.println("           RSA 密钥对生成成功");
        System.out.println("============================================================");
        System.out.println("\n【前端公钥】（配置到 sipan-blog-frontend/src/utils/rsa.js）：\n");
        System.out.println(publicKey);
        System.out.println("\n【后端私钥】（配置到 application.properties）：\n");
        System.out.println(privateKey);
        System.out.println("\n============================================================");
        System.out.println("提示：请将私钥配置到 application.properties 的 rsa.private-key 字段");
        System.out.println("============================================================");
        System.out.println("\n");
    }
}
