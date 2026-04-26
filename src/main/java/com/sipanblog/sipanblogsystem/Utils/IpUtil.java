package com.sipanblog.sipanblogsystem.Utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * IP 地址工具类
 * 用于获取客户端真实 IP 地址，支持反向代理场景
 */
public class IpUtil {

    /**
     * 获取客户端真实 IP 地址
     * 优先从代理头中获取，适用于 Nginx 等反向代理场景
     *
     * @param request HTTP 请求对象
     * @return 客户端 IP 地址
     */
    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

        // 1. 尝试从 X-Forwarded-For 头获取（标准代理头）
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            // X-Forwarded-For 可能包含多个 IP，格式：client, proxy1, proxy2
            // 取第一个 IP 为客户端真实 IP
            int index = ip.indexOf(",");
            if (index != -1) {
                ip = ip.substring(0, index);
            }
            return ip.trim();
        }

        // 2. 尝试从 X-Real-IP 头获取（Nginx 常用）
        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }

        // 3. 尝试从 Proxy-Client-IP 头获取（WebLogic 插件）
        ip = request.getHeader("Proxy-Client-IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }

        // 4. 尝试从 WL-Proxy-Client-IP 头获取（WebLogic 插件）
        ip = request.getHeader("WL-Proxy-Client-IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }

        // 5. 尝试从 HTTP_CLIENT_IP 头获取
        ip = request.getHeader("HTTP_CLIENT_IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }

        // 6. 尝试从 HTTP_X_FORWARDED_FOR 头获取
        ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }

        // 7. 最后使用 getRemoteAddr()（直连场景）
        ip = request.getRemoteAddr();
        
        // 处理 IPv6 本地地址
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            ip = "127.0.0.1";
        }

        return ip != null ? ip.trim() : "unknown";
    }
}
