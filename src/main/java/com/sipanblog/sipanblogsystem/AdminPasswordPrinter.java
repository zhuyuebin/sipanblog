package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Utils.PasswordEncoderUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 初始密码打印工具（仅用于首次启动时显示管理员密码）
 * 运行后会输出默认管理员密码信息
 */
@Component
public class AdminPasswordPrinter implements CommandLineRunner {

    @Override
  public void run(String... args) throws Exception {
        String defaultPassword= "Admin@123456";
        
        // 已禁用控制台输出管理员账号信息
        // System.out.println("\n");
        // System.out.println("============================================================");
        // System.out.println("           思盘博客系统 - 超级管理员账号信息");
        // System.out.println("============================================================");
        // System.out.println("用户名：admin");
        // System.out.println("密  码：" + defaultPassword);
        // System.out.println("邮  箱：admin@sipanblog.com");
        // System.out.println("角  色：SUPER_ADMIN");
        // System.out.println("------------------------------------------------------------");
        // System.out.println("提示：首次登录后请立即修改密码以确保系统安全");
        // System.out.println("============================================================");
        // System.out.println("\n");
        
        // 注意：init.sql 中已预置加密密码，对应明文密码为 Admin@123456
        // System.out.println("提示：数据库密码已使用 BCrypt 加密存储");
    }
}
