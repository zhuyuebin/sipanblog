package com.sipanblog.sipanblogsystem.Config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

/**
 * 文件访问日志拦截器
 */
@Slf4j
@Component
public class FileAccessInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        
        // 只记录 /files/ 开头的请求
        if (uri.startsWith("/files/")) {
            log.info("📥 [FileAccess] 收到文件请求：{}", uri);
            log.info("📥 [FileAccess] Method: {}", request.getMethod());
            log.info("📥 [FileAccess] Content-Type: {}", request.getContentType());
        }
        
        return true;
    }
}
