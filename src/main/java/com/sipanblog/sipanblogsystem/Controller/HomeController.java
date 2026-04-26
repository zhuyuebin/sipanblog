package com.sipanblog.sipanblogsystem.Controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页 Controller
 */
@RestController
public class HomeController {

    /**
     * 首页欢迎信息
     */
    @GetMapping("/")
    public String home() {
        return "欢迎来到思攀博客系统！<br>" +
               "API 文档请访问：/swagger-ui/index.html<br>" +
               "管理后台请启动前端项目后访问对应地址";
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
