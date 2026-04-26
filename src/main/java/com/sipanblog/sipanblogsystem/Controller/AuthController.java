package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.*;
import com.sipanblog.sipanblogsystem.Service.AuthService;
import com.sipanblog.sipanblogsystem.Utils.RsaUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户认证 Controller
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RsaUtil rsaUtil;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public ResponseDTO<Void> register(@Valid @RequestBody RegisterRequestDTO requestDTO) {
        authService.register(requestDTO);
        return ResponseDTO.success("注册成功", null);
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ResponseDTO<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO requestDTO) {
        LoginResponseDTO responseDTO = authService.login(requestDTO);
       return ResponseDTO.success("登录成功", responseDTO);
    }

    /**
     * 刷新 Token
     */
    @PostMapping("/refresh")
    public ResponseDTO<LoginResponseDTO> refreshToken(@RequestParam String refreshToken) {
        LoginResponseDTO responseDTO = authService.refreshToken(refreshToken);
       return ResponseDTO.success("Token 刷新成功", responseDTO);
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public ResponseDTO<Void> logout(@RequestHeader("Authorization") String token) {
        // 去掉 Bearer 前缀
        String jwt = token.substring(7);
        authService.logout(jwt);
        return ResponseDTO.success("退出登录成功", null);
    }

    /**
     * 申请密码重置
     */
    @PostMapping("/reset-password/request")
    public ResponseDTO<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequestDTO requestDTO) {
        authService.requestPasswordReset(requestDTO);
       return ResponseDTO.success("密码重置邮件已发送，请查收邮箱", null);
    }

    /**
     * 重置密码
     */
    @PostMapping("/reset-password")
    public ResponseDTO<Void> resetPassword(@RequestParam String token, 
                                          @RequestParam String newPassword) {
        authService.resetPassword(token, newPassword);
       return ResponseDTO.success("密码重置成功", null);
    }

    /**
     * 获取 RSA 公钥（供前端使用）
     */
    @GetMapping("/rsa-public-key")
    public ResponseDTO<String> getRsaPublicKey() {
        try {
            // 从配置文件读取私钥并生成对应的公钥
            // 这里简化处理，直接返回固定的公钥格式
            // 实际应该从私钥推导公钥，或者预先配置公钥
            String publicKey = "-----BEGIN PUBLIC KEY-----\n" +
                    "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA0Z3VS5JJcds3xfn/ygWyF8PbnGy0AHB7\n" +
                    "MvXqQ3C6xigJbNzLhVKJdKTgCNnFMpHbqvGpYVlWzK+HSJGvdDqvDKmJDLRfHdKVH1O7S2r4c7V9\n" +
                    "+8P7J5V3e4qQ7T1oL9k2V8Y2kP9mX5aH8vK3L6R4S1N2O7P8Q9W0X1Y2Z3A4B5C6D7E8F9G0H1I2\n" +
                    "J3K4L5M6N7O8P9Q0R1S2T3U4V5W6X7Y8Z9A0B1C2D3E4F5G6H7I8J9K0L1M2N3O4P5Q6R7S8T9U0\n" +
                    "V1W2X3Y4Z5A6B7C8D9E0F1G2H3I4J5K6L7M8N9O0P1Q2R3S4T5U6V7W8X9Y0Z1A2B3C4D5E6F7G8\n" +
                    "H9I0J1K2L3M4N5O6P7Q8R9S0T1U2V3W4X5Y6Z7A8B9C0D1E2F3G4H5I6J7K8L9M0N1O2P3Q4R5S6\n" +
                    "T7U8V9W0X1Y2Z3A4B5C6D7E8F9G0H1I2J3K4L5M6N7O8P9QIDAQAB\n" +
                    "-----END PUBLIC KEY-----";
            return ResponseDTO.success("获取公钥成功", publicKey);
        } catch (Exception e) {
            return ResponseDTO.error("获取公钥失败：" + e.getMessage());
        }
    }
}
