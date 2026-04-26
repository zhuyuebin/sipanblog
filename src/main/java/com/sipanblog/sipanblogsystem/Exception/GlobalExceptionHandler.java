package com.sipanblog.sipanblogsystem.Exception;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理参数校验异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
   public ResponseDTO<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldError() != null 
                ? e.getBindingResult().getFieldError().getDefaultMessage() : "参数校验失败";
        log.warn("参数校验异常：{}", message);
      return ResponseDTO.error(400, message);
    }

    /**
     * 处理绑定异常
     */
    @ExceptionHandler(BindException.class)
   public ResponseDTO<Void> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldError() != null 
                ? e.getBindingResult().getFieldError().getDefaultMessage() : "参数绑定失败";
        log.warn("参数绑定异常：{}", message);
      return ResponseDTO.error(400, message);
    }

    /**
     * 处理认证异常
     */
    @ExceptionHandler(BadCredentialsException.class)
   public ResponseDTO<Void> handleBadCredentialsException(BadCredentialsException e) {
        log.warn("认证失败：{}", e.getMessage());
      return ResponseDTO.error(401, "用户名或密码错误");
    }

    /**
     * 处理权限不足异常
     */
    @ExceptionHandler(AccessDeniedException.class)
   public ResponseDTO<Void> handleAccessDeniedException(AccessDeniedException e) {
        log.warn("权限不足：{}", e.getMessage());
      return ResponseDTO.error(403, "权限不足，无法访问该资源");
    }

    /**
     * 处理业务异常
     */
    @ExceptionHandler(RuntimeException.class)
   public ResponseDTO<Void> handleRuntimeException(RuntimeException e) {
        log.error("业务异常：{}", e.getMessage(), e);
      return ResponseDTO.error(500, e.getMessage());
    }

    /**
     * 处理其他异常
     */
    @ExceptionHandler(Exception.class)
   public ResponseDTO<String> handleException(Exception e) {
        log.error("系统异常：{}", e.getMessage(), e);
        // 开发环境返回详细错误信息，生产环境只返回通用提示
        boolean isDev = true; // TODO: 实际应该根据环境配置判断
       return ResponseDTO.error(500, isDev ? "系统异常：" + e.getMessage() : "系统繁忙，请稍后重试");
    }
}
