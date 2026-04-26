package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.DTO.UserInfoDTO;
import com.sipanblog.sipanblogsystem.Service.RealnameService;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * 实名认证 Controller
 */
@RestController
@RequestMapping("/api/realname")
@RequiredArgsConstructor
public class RealnameController {

    private final RealnameService realnameService;

    /**
     * 获取用户实名认证状态
     */
    @GetMapping("/status")
  public ResponseDTO<UserInfoDTO> getRealnameStatus() {
        // 从 SecurityContext 中获取当前登录用户
        org.springframework.security.core.Authentication authentication = 
            org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated()) {
          return ResponseDTO.error(401, "请先登录");
        }
        
        // 从 UserDetails 的 password 字段获取 userId（在 JwtAuthenticationFilter 中设置）
        String userId = ((org.springframework.security.core.userdetails.User) authentication.getPrincipal()).getPassword();
       UserInfoDTO userInfo = realnameService.getRealnameInfo(userId);
     return ResponseDTO.success(userInfo);
    }

    /**
     * 提交实名认证申请
     */
    @PostMapping("/apply")
  public ResponseDTO<Void> submitRealnameApplication(
            @Valid @RequestBody RealnameApplyRequestDTO requestDTO) {
        
        // 从 SecurityContext 中获取当前登录用户
        org.springframework.security.core.Authentication authentication = 
            org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated()) {
         return ResponseDTO.error(401, "请先登录");
        }

        // 从 UserDetails 的 password 字段获取 userId（在 JwtAuthenticationFilter 中设置）
        String userId = ((org.springframework.security.core.userdetails.User) authentication.getPrincipal()).getPassword();
    realnameService.submitRealnameApplication(
           userId,
           requestDTO.getRealName(),
           requestDTO.getIdCard(),
           requestDTO.getPhone(),
           requestDTO.getNickname()
       );

  return ResponseDTO.success("实名认证申请已提交，请等待审核", null);
    }

    /**
     * 实名认证申请请求 DTO
     */
    @Data
  public static class RealnameApplyRequestDTO {
        
        @NotBlank(message = "真实姓名不能为空")
       private String realName;

        @NotBlank(message = "身份证号不能为空")
       private String idCard;

        @NotBlank(message = "手机号不能为空")
       private String phone;

       private String nickname;
    }
}
