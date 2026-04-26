package com.sipanblog.sipanblogsystem.Utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * RSA 加解密工具类
 * 用于前端密码加密传输的解密
 */
@Slf4j
@Component
public class RsaUtil {

    @Value("${rsa.private-key:}")
    private String privateKey;

    private static final String ALGORITHM = "RSA";
    private static final String TRANSFORMATION = "RSA/ECB/PKCS1Padding";

    /**
     * 使用私钥解密数据
     * @param encryptedData - 加密后的 Base64 字符串
     * @return 解密后的明文
     */
    public String decrypt(String encryptedData) {
        try {
            // 如果未配置私钥，直接返回原文（兼容未加密的情况）
            if (privateKey == null || privateKey.trim().isEmpty()) {
                log.warn("RSA 私钥未配置，返回原始数据");
                return encryptedData;
            }

            // Base64 解码
            byte[] encryptedBytes = Base64.getDecoder().decode(encryptedData);

            // 获取私钥
            PrivateKey privKey = getPrivateKey();

            // 创建 Cipher 对象
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            
            // 初始化为解密模式
            cipher.init(Cipher.DECRYPT_MODE, privKey);

            // 解密
            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

            String decrypted = new String(decryptedBytes, StandardCharsets.UTF_8);
            log.debug("RSA 解密成功，原始长度：{}, 解密后长度：{}", encryptedData.length(), decrypted.length());
            
            return decrypted;
        } catch (Exception e) {
            log.error("RSA 解密失败：{}", e.getMessage(), e);
            throw new RuntimeException("密码解密失败", e);
        }
    }

    /**
     * 获取私钥对象
     */
    private PrivateKey getPrivateKey() throws Exception {
        // 移除 PEM 格式的头尾标记和换行符
        String privateKeyPEM = privateKey
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replaceAll("\\s+", "");

        // Base64 解码
        byte[] keyBytes = Base64.getDecoder().decode(privateKeyPEM);

        // 创建 PKCS#8 密钥规范
        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);

        // 生成私钥
        KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
        return keyFactory.generatePrivate(keySpec);
    }

    /**
     * 生成 RSA 密钥对（用于初始化）
     * @return 密钥对信息（包含公钥和私钥）
     */
    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance(ALGORITHM);
        keyPairGen.initialize(2048); // 使用 2048 位密钥长度
        return keyPairGen.generateKeyPair();
    }

    /**
     * 格式化公钥为 PEM 格式（用于前端配置）
     */
    public static String formatPublicKey(PublicKey publicKey) {
        String encoded = Base64.getEncoder().encodeToString(publicKey.getEncoded());
        StringBuilder pem = new StringBuilder("-----BEGIN PUBLIC KEY-----\n");
        
        // 每 64 个字符换行
        for (int i = 0; i < encoded.length(); i += 64) {
            int end = Math.min(i + 64, encoded.length());
            pem.append(encoded.substring(i, end)).append("\n");
        }
        
        pem.append("-----END PUBLIC KEY-----");
        return pem.toString();
    }

    /**
     * 格式化私钥为 PEM 格式
     */
    public static String formatPrivateKey(PrivateKey privateKey) {
        String encoded = Base64.getEncoder().encodeToString(privateKey.getEncoded());
        StringBuilder pem = new StringBuilder("-----BEGIN PRIVATE KEY-----\n");
        
        // 每 64 个字符换行
        for (int i = 0; i < encoded.length(); i += 64) {
            int end = Math.min(i + 64, encoded.length());
            pem.append(encoded.substring(i, end)).append("\n");
        }
        
        pem.append("-----END PRIVATE KEY-----");
        return pem.toString();
    }
}
