package com.sipanblog.sipanblogsystem.Utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码加密工具类
 * 用于生成 BCrypt 加密密码（主要用于初始化超级管理员密码）
 */
public class PasswordEncoderUtil {

    /**
     * 使用 BCrypt 加密密码
     * @param rawPassword 明文密码
     * @return 加密后的密码
     */
   public static String encode(String rawPassword) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
       return encoder.encode(rawPassword);
    }

    /**
     * 验证密码是否匹配
     * @param rawPassword 明文密码
     * @param encodedPassword 加密后的密码
     * @return 是否匹配
     */
   public static boolean matches(String rawPassword, String encodedPassword) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
       return encoder.matches(rawPassword, encodedPassword);
    }

    /**
     * 主函数，用于生成初始密码的哈希值
     * @param args 参数
     */
   public static void main(String[] args) {
        try {
            // 默认密码
            String defaultPassword = "Admin@123456";
            
            // 生成加密密码（每次运行都会生成不同的哈希值，这是正常的）
            String encodedPassword = encode(defaultPassword);
            
            System.out.println("===========================================");
            System.out.println("明文密码：" + defaultPassword);
            System.out.println("BCrypt 加密密码：" + encodedPassword);
            System.out.println("===========================================");
            System.out.println("\n请将此加密密码复制到 init.sql 中的 sys_auth_index 表的 HashPassword 字段");
            System.out.println("\n示例 SQL:");
            System.out.println ("'...', 'admin', '" + encodedPassword + "', ...);");
            
            // 验证加密是否正确
            boolean matches = matches(defaultPassword, encodedPassword);
            System.out.println("\n密码验证结果：" + (matches ? "✓ 成功" : "✗ 失败"));
            System.out.println("\n提示：BCrypt 每次生成的哈希值不同是正常的，只要验证通过即可使用");
        } catch (NoClassDefFoundError e) {
            System.err.println("错误：找不到 BCryptPasswordEncoder 类");
            System.err.println("原因：Spring Security 依赖未正确加载");
            System.err.println("\n解决方案：");
            System.err.println("1. 确保 Maven 依赖已下载完成");
            System.err.println("2. 重新编译项目：mvn clean compile");
            System.err.println("3. 在 IDE 中执行：Maven -> Reload Project");
            System.err.println("\n详细错误信息：" + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("发生错误：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
