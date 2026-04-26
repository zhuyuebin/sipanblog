package com.sipanblog.sipanblogsystem.Component;

import com.sipanblog.sipanblogsystem.Entity.SysOperLogEntity;
import com.sipanblog.sipanblogsystem.Enum.BusinessTypeEnum;
import com.sipanblog.sipanblogsystem.Enum.OperStatusEnum;
import com.sipanblog.sipanblogsystem.Service.OperLogService;
import com.sipanblog.sipanblogsystem.Utils.IpUtil;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 操作日志切面 - 自动记录 controller 层的操作
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperLogAspect {

    private static final String LOG_PREFIX = "[操作日志切面]";
    
    private final OperLogService operLogService;
    private final JwtUtil jwtUtil;

    /**
     * 定义切点：controller 层的所有方法
     */
    @Pointcut("execution(* com.sipanblog.sipanblogsystem.Controller..*.*(..))")
    public void operLogPointcut() {
    }

    /**
     * 环绕通知：记录操作日志
     */
    @Around("operLogPointcut()")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        long startTime = System.currentTimeMillis();
        
        // 获取请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes != null ? attributes.getRequest() : null;
        
        // 构建操作日志实体
        SysOperLogEntity operLog = new SysOperLogEntity();
        operLog.setId(UUID.randomUUID().toString());
        operLog.setOperTime(LocalDateTime.now());
        
        try {
            // 设置基本信息
            if (request != null) {
                operLog.setOperIp(IpUtil.getClientIp(request));
                operLog.setOperUrl(request.getRequestURI());
                operLog.setRequestMethod(request.getMethod());
                operLog.setUserAgent(request.getHeader("User-Agent"));
            }
            
            // 设置方法和模块
            String className = point.getTarget().getClass().getName();
            String methodName = point.getSignature().getName();
            operLog.setMethod(className + "." + methodName);
            
            // 从类名提取模块名（简化版）
            String simpleClassName = point.getTarget().getClass().getSimpleName();
            operLog.setModule(extractModule(simpleClassName));
            
            // 从方法名推断业务类型（简化版）
            operLog.setBusinessType(extractBusinessType(methodName));
            
            // 获取当前登录用户
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated() 
                    && !"anonymousUser".equals(authentication.getPrincipal())) {
                
                // 正确获取用户名：从 UserDetails 对象的 username 属性获取
                String username;
                Object principal = authentication.getPrincipal();
                if (principal instanceof org.springframework.security.core.userdetails.User) {
                    // Spring Security User 对象，使用 getUsername() 方法
                    username = ((org.springframework.security.core.userdetails.User) principal).getUsername();
                } else if (principal instanceof String) {
                    // 字符串类型直接使用
                    username = (String) principal;
                } else {
                    // 其他类型转为字符串
                    username = principal.toString();
                }
                
                // 截取用户名，确保不超过数据库字段长度（VARCHAR(50)）
                if (username != null && username.length() > 50) {
                    username = username.substring(0, 50);
                }
                operLog.setUsername(username);
                
                // 尝试从 JWT token 中获取用户 ID
                if (request != null) {
                    String token = request.getHeader("Authorization");
                    if (token != null && token.startsWith("Bearer ")) {
                        token = token.substring(7);
                        try {
                            String userId = jwtUtil.getUserIdFromToken(token);
                            operLog.setUserId(userId);
                        } catch (Exception e) {
                            log.warn("{} 解析 JWT token 失败：{}", LOG_PREFIX, e.getMessage());
                        }
                    }
                }
            }
            
            // 执行目标方法
            Object result = point.proceed();
            
            // 设置成功状态
            operLog.setStatus(OperStatusEnum.SUCCESS);
            operLog.setJsonResult(result != null ? result.toString() : null);
            
            return result;
            
        } catch (Throwable t) {
            // 设置失败状态
            operLog.setStatus(OperStatusEnum.FAILED);
            operLog.setErrorMsg(t.getMessage());
            throw t;
            
        } finally {
            // 计算耗时并保存日志
            long costTime = System.currentTimeMillis() - startTime;
            operLog.setCostTime(costTime);
            
            try {
                operLogService.saveOperLog(operLog);
                log.debug("{} 保存操作日志：module={}, method={}, status={}, costTime={}ms",
                        LOG_PREFIX, operLog.getModule(), operLog.getMethod(), 
                        operLog.getStatus(), costTime);
            } catch (Exception e) {
                log.error("{} 保存操作日志失败：{}", LOG_PREFIX, e.getMessage(), e);
            }
        }
    }

    /**
     * 从类名提取模块名
     */
    private String extractModule(String simpleClassName) {
        if (simpleClassName.contains("User")) return "用户管理";
        if (simpleClassName.contains("Role")) return "角色管理";
        if (simpleClassName.contains("Permission")) return "权限管理";
        if (simpleClassName.contains("Blog")) return "博客管理";
        if (simpleClassName.contains("Tag")) return "标签管理";
        if (simpleClassName.contains("Comment")) return "评论管理";
        if (simpleClassName.contains("Report")) return "举报管理";
        if (simpleClassName.contains("Notification")) return "通知管理";
        if (simpleClassName.contains("Realname")) return "实名认证";
        if (simpleClassName.contains("Audit")) return "审核管理";
        if (simpleClassName.contains("OperLog")) return "操作日志";
        if (simpleClassName.contains("Dashboard")) return "仪表盘";
        return "系统管理";
    }

    /**
     * 从方法名提取业务类型
     */
    private BusinessTypeEnum extractBusinessType(String methodName) {
        if (methodName.contains("save") || methodName.contains("create") || methodName.contains("add") || methodName.contains("insert")) {
            return BusinessTypeEnum.INSERT;
        }
        if (methodName.contains("update") || methodName.contains("edit") || methodName.contains("modify")) {
            return BusinessTypeEnum.UPDATE;
        }
        if (methodName.contains("delete") || methodName.contains("remove")) {
            return BusinessTypeEnum.DELETE;
        }
        if (methodName.contains("export")) {
            return BusinessTypeEnum.EXPORT;
        }
        if (methodName.contains("import")) {
            return BusinessTypeEnum.IMPORT;
        }
        if (methodName.contains("grant") || methodName.contains("authorize") || methodName.contains("audit")) {
            return BusinessTypeEnum.GRANT;
        }
        return BusinessTypeEnum.OTHER;
    }
}
