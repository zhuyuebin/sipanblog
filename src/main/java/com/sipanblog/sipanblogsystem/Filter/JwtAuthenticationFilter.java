package com.sipanblog.sipanblogsystem.Filter;

import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import com.sipanblog.sipanblogsystem.Service.PermissionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * JWT 认证过滤器
 */
@Component
@NoArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
   private JwtUtil jwtUtil;

   @Autowired
  private PermissionService permissionService;
    
    // 手动创建 logger，不依赖 Lombok
   private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Override
 protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
       try {
           // 从请求头中获取 JWT 令牌
           String jwt = getJwtFromRequest(request);

          if (StringUtils.hasText(jwt)) {
              log.debug("从请求头获取到 JWT token: {}", jwt.substring(0, Math.min(20, jwt.length())) + "...");
               
               // 验证 Token
              if (jwtUtil.validateToken(jwt)) {
                   // 从 Token 中获取用户名和用户 ID
                   String username = jwtUtil.getUsernameFromToken(jwt);
                   String userId = jwtUtil.getUserIdFromToken(jwt);

                   log.debug("JWT Token 解析成功 - username: {}, userId: {}", username, userId);

                   // 加载用户角色和权限
                  List<String> roles = permissionService.getUserRoles(userId);
                  List<String> permissions = permissionService.getUserPermissions(userId);

                  log.debug("用户角色和权限 - roles: {}, permissions: {}", roles, permissions);

                  // 【关键修复】如果用户没有任何角色，赋予默认的 USER 角色
                  if (roles == null || roles.isEmpty()) {
                      roles = new ArrayList<>();
                      roles.add("USER");
                      log.info("用户 {} 没有分配角色，自动赋予默认角色 USER", username);
                  }

                   // 创建 Spring Security 用户对象（将 userId 作为密码存储，后续通过 userDetails 获取）
                  UserDetails principal = User.withUsername(username)
                          .password(userId)  // 将 userId 存储在 password 字段
                          .authorities(roles.stream()
                              .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                              .collect(Collectors.toList()))
                          .build();

                   // 设置认证信息
                  UsernamePasswordAuthenticationToken authentication= 
                         new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                  authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                  SecurityContextHolder.getContext().setAuthentication(authentication);

                  log.info("JWT 认证成功，用户：{}, ID: {}, 角色：{}", username, userId, roles);
              } else {
                  log.warn("JWT 验证失败 - token: {}", jwt != null ? jwt.substring(0, Math.min(20, jwt.length())) + "..." : "null");
              }
          } else {
              log.debug("请求头中未找到 JWT 令牌，该请求将以匿名方式处理");
          }
      } catch (Exception ex) {
          log.error("JWT 认证失败：{}", ex.getMessage(), ex);
      }

      filterChain.doFilter(request, response);
   }

    /**
     * 从请求头中获取 JWT 令牌
     */
    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
           return bearerToken.substring(7);
        }
       return null;
    }
}
