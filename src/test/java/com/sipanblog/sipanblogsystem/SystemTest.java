package com.sipanblog.sipanblogsystem;

import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 系统测试类
 */
@SpringBootTest
public class SystemTest {

    /**
     * 测试 UUID 生成
     */
    @Test
  public void testUuidGeneration() {
        String uuid = UuidUtil.generate();
        System.out.println("生成的 UUID: " + uuid);
        System.out.println("长度：" + uuid.length());
       assert uuid.length() == 32 : "UUID 长度应该为 32";
    }

    /**
     * 测试上下文加载
     */
    @Test
  public void contextLoads() {
       System.out.println("Spring Boot 上下文加载成功");
    }
}
