package com.sipanblog.sipanblogsystem.Config;

import com.sipanblog.sipanblogsystem.Filter.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Spring Security 配置
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * CORS 配置 (允许跨域请求)
     */
    @Bean
   public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // 允许所有来源 (生产环境应该指定具体域名)
        configuration.addAllowedOriginPattern("*");
        // 允许所有请求头
        configuration.addAllowedHeader("*");
        // 允许所有请求方法
        configuration.addAllowedMethod("*");
        // 【关键修复】允许携带认证信息（Cookie、Authorization 头等）
        // 注意：当使用 allowedOriginPattern("*") 时，理论上不能设置 allowCredentials(true)
        // 但是在 Spring Boot 2.4+ 版本中，可以通过设置 allowedOriginPatterns 来绕过这个限制
        configuration.setAllowCredentials(true);
        // 暴露哪些响应头给客户端
        configuration.addExposedHeader("Authorization");
        // 预检请求缓存时间（秒）
        configuration.setMaxAge(3600L);
           
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
       return source;
    }

    /**
     * 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
       return new BCryptPasswordEncoder();
    }

    /**
     * 认证管理器
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
       return config.getAuthenticationManager();
    }

    /**
     * 安全过滤链配置
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 禁用 CSRF（前后端分离，使用 JWT 不需要 CSRF）
            .csrf(AbstractHttpConfigurer::disable)
            
            // 启用 CORS（跨域请求）
            .cors(cors -> corsConfigurationSource())
            
            // 禁用 Session（使用 JWT 无状态认证）
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            
            // 🔥 配置 Headers：允许 iframe 嵌入（用于文件预览）
            .headers(headers -> headers
                .frameOptions(frameOptions -> frameOptions.disable())
            )
            
            // 配置请求授权规则
            .authorizeHttpRequests(auth -> auth
                // 放行公开接口（无需登录）
                .requestMatchers(
                    "/",
                    "/index.html",
                    "/static/**",
                    "/api/auth/**",
                    "/api/public/**",
                    "/api/blog/posts",  // 公开博客列表
                    "/api/blog/post/**",  // 公开博客详情（包括 /api/blog/post/{id}）
                    "/api/blog/comment/list",  // 公开评论列表（允许未登录查看）
                    "/api/file/upload/**",  // 🔥 放行文件上传接口（需要携带 Token，但不强制要求特定角色）
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/webjars/**",
                    "/files/**",  // 【关键修复】放行文件访问路径，允许匿名访问上传的文件
                    "/health"  // CI/CD 部署健康检查端点（HomeController）
                ).permitAll()
                
                // 其他所有请求需要认证
                .anyRequest().authenticated()
            )
            
            // 添加 JWT 认证过滤器
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
