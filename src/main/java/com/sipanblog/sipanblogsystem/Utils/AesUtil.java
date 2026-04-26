package com.sipanblog.sipanblogsystem.Utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES 加密工具类（使用 GCM 模式）
 */
@Slf4j
@Component
public class AesUtil {

    @Value("${aes.key:your-256-bit-aes-secret-key-must-be-long-enough}")
    private String aesKey;

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE = 256;
    private static final int GCM_IV_LENGTH = 12; // 96 bits
    private static final int GCM_TAG_LENGTH = 128; // 128 bits

    /**
     * 加密
     * @param plainText 明文
     * @return 密文（Base64 编码）
     */
  public String encrypt(String plainText) {
        try {
            byte[] iv = generateIv();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey(), parameterSpec);

            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            
            // 将 IV 和密文合并存储（前 12 字节是 IV）
            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + encryptedBytes.length);
            byteBuffer.put(iv);
            byteBuffer.put(encryptedBytes);

          return Base64.getEncoder().encodeToString(byteBuffer.array());
        } catch (Exception e) {
            log.error("AES 加密失败", e);
            throw new RuntimeException("加密失败", e);
        }
    }

    /**
     * 解密
     * @param cipherText 密文（Base64 编码）
     * @return 明文
     */
  public String decrypt(String cipherText) {
        try {
            byte[] decodedBytes = Base64.getDecoder().decode(cipherText);
            
            // 提取 IV（前 12 字节）
            ByteBuffer byteBuffer = ByteBuffer.wrap(decodedBytes);
            byte[] iv = new byte[GCM_IV_LENGTH];
            byteBuffer.get(iv);

            // 提取密文
            byte[] encryptedBytes = new byte[byteBuffer.remaining()];
            byteBuffer.get(encryptedBytes);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), parameterSpec);

            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
          return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("AES 解密失败", e);
            throw new RuntimeException("解密失败", e);
        }
    }

    /**
     * 生成随机 IV
     */
   private byte[] generateIv() {
        SecureRandom secureRandom = new SecureRandom();
       byte[] iv = new byte[GCM_IV_LENGTH];
      secureRandom.nextBytes(iv);
     return iv;
    }

    /**
     * 获取密钥
     */
   private SecretKey getSecretKey() {
        try {
            // 使用 SHA-256 哈希函数将密钥字符串转换为 256 位的密钥字节
            byte[] keyBytes = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(aesKey.getBytes(StandardCharsets.UTF_8));
            return new javax.crypto.spec.SecretKeySpec(keyBytes, ALGORITHM);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("生成密钥失败", e);
        }
    }
}
