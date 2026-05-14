package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.RecommendPostDTO;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Service.RecommendService;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文章推荐Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/blog")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;
    private final JwtUtil jwtUtil;

    /**
     * 获取个性化推荐文章列表
     * 
     * @param request HTTP请求（用于获取Token）
     * @param limit   推荐数量（默认10）
     * @return 推荐文章列表
     */
    @GetMapping("/recommend")
    public ResponseDTO<List<RecommendPostDTO>> getRecommendations(
            HttpServletRequest request,
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        
        // 尝试从Token中获取用户ID
        String userId = getUserIdFromToken(request);
        
        log.info("获取推荐文章: userId={}, limit={}", userId, limit);
        
        List<RecommendPostDTO> recommendations = recommendService.getRecommendations(userId, limit);
        
        return ResponseDTO.success(recommendations);
    }

    /**
     * 清除当前用户的推荐缓存
     * （用于用户产生新行为后刷新推荐）
     */
    @PostMapping("/recommend/clear-cache")
    public ResponseDTO<Void> clearCache(HttpServletRequest request) {
        String userId = getUserIdFromToken(request);
        
        if (userId == null) {
            return ResponseDTO.error("未登录");
        }
        
        recommendService.clearUserCache(userId);
        log.info("清除推荐缓存: userId={}", userId);
        
        return ResponseDTO.success("缓存已清除", null);
    }

    /**
     * 从请求中获取用户ID
     */
    private String getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && !token.isEmpty() && token.startsWith("Bearer ")) {
            try {
                token = token.substring(7);
                return jwtUtil.getUserIdFromToken(token);
            } catch (Exception e) {
                log.debug("Token无效或过期，视为未登录用户");
            }
        }
        return null;
    }
}
