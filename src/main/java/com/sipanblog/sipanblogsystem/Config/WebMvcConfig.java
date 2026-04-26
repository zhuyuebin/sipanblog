package com.sipanblog.sipanblogsystem.Config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 配置
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 配置静态资源处理器
     */
    @Autowired
    private FileUploadConfig fileUploadConfig;
    
    @Autowired
    private FileAccessInterceptor fileAccessInterceptor;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置静态资源映射
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .addResourceLocations("classpath:/public/")
                .addResourceLocations("classpath:/resources/")
                .addResourceLocations("classpath:/META-INF/resources/");
        
        // 配置文件上传的静态资源访问
        // /files/** → file:upload-files/
        String uploadLocation = "file:" + fileUploadConfig.getLocation() + "/";
        System.out.println("🔧 [WebMvcConfig] 配置文件上传映射：/files/** -> " + uploadLocation);
        System.out.println("🔧 [WebMvcConfig] fileUploadConfig.getLocation() = " + fileUploadConfig.getLocation());
        System.out.println("🔧 [WebMvcConfig] fileUploadConfig.getAccessUrl() = " + fileUploadConfig.getAccessUrl());
        
        registry.addResourceHandler(fileUploadConfig.getAccessUrl() + "**")
                .addResourceLocations(uploadLocation)
                .setCachePeriod(0); // 开发环境不缓存
        
        // 【关键修复】添加默认头像等静态资源的访问
        // /files/default/** → classpath:/static/default/
        registry.addResourceHandler(fileUploadConfig.getAccessUrl() + "default/**")
                .addResourceLocations("classpath:/static/default/");
    }

    /**
     * 配置视图控制器
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // 首页映射
        registry.addViewController("/").setViewName("forward:/index.html");
    }
    
    /**
     * 配置拦截器
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(fileAccessInterceptor)
                .addPathPatterns("/files/**");
    }
}
