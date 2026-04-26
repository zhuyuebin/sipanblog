package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.BlogLikeRecordVO;
import com.sipanblog.sipanblogsystem.DTO.LikeActionDTO;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Enum.LikeTargetTypeEnum;
import com.sipanblog.sipanblogsystem.Service.BlogLikeService;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 点赞 Controller
 */
@RestController
@RequestMapping("/api/blog/like")
@RequiredArgsConstructor
public class BlogLikeController {

    private final BlogLikeService blogLikeService;
    private final JwtUtil jwtUtil;

    /**
     * 切换点赞状态（点赞/取消点赞）
     * @param token 用户 Token
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return 点赞操作结果
     */
    @PostMapping("/toggle")
    public ResponseDTO<LikeActionDTO> toggleLike(
            @RequestHeader("Authorization") String token,
            @RequestParam Integer targetType,
            @RequestParam String targetId) {
        
        try {
            String userId = getUserIdFromToken(token);
            LikeActionDTO result = blogLikeService.toggleLike(userId, targetType, targetId);
            return ResponseDTO.success(result.getMessage(), result);
        } catch (IllegalArgumentException e) {
            // Token 无效
            return ResponseDTO.error(401, "Token 无效或已过期");
        } catch (Exception e) {
            // 其他异常
            return ResponseDTO.error(500, "点赞操作失败：" + e.getMessage());
        }
    }

    /**
     * 获取点赞数量
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return 点赞数量
     */
    @GetMapping("/count")
    public ResponseDTO<Long> getLikeCount(
            @RequestParam Integer targetType,
            @RequestParam String targetId) {
        
        Long count = blogLikeService.countLikes(targetType, targetId);
        return ResponseDTO.success(count);
    }

    /**
     * 检查当前用户是否已点赞
     * @param token 用户 Token
     * @param targetType 目标类型（1-文章，2-评论）
     * @param targetId 目标 ID
     * @return true-已点赞，false-未点赞
     */
    @GetMapping("/is-liked")
    public ResponseDTO<Boolean> isLiked(
            @RequestHeader("Authorization") String token,
            @RequestParam Integer targetType,
            @RequestParam String targetId) {
        
        try {
            String userId = getUserIdFromToken(token);
            Boolean liked = blogLikeService.isLiked(userId, targetType, targetId);
            return ResponseDTO.success(liked);
        } catch (IllegalArgumentException e) {
            // Token 无效
            return ResponseDTO.error(401, "Token 无效或已过期");
        } catch (Exception e) {
            // 其他异常
            return ResponseDTO.error(500, "检查点赞状态失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询点赞记录列表（管理端）
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param targetType 目标类型（可选，1-文章，2-评论）
     * @param username 用户名关键词（可选）
     * @return 分页结果
     */
    @GetMapping("/admin/list")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Map<String, Object>> listLikeRecords(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer targetType,
            @RequestParam(required = false) String username) {
        
        Page<BlogLikeRecordVO> result = blogLikeService.listLikeRecords(pageNum, pageSize, targetType, username);
        
        Map<String, Object> response = new HashMap<>();
        response.put("records", result.getRecords());
        response.put("total", result.getTotal());
        response.put("size", result.getSize());
        response.put("current", result.getCurrent());
        response.put("pages", result.getPages());
        // 添加系统总点赞数（不受搜索条件影响）
        response.put("totalLikeCount", blogLikeService.getTotalLikeCount());
        
        return ResponseDTO.success(response);
    }

    /**
     * 从 Token 中获取用户 ID
     */
    private String getUserIdFromToken(String token) {
        if (token.startsWith("Bearer")) {
            token = token.substring(7);
        }
        // 验证 token 是否有效
        if (!jwtUtil.validateToken(token)) {
            throw new IllegalArgumentException("Token 无效或已过期");
        }
        return jwtUtil.getUserIdFromToken(token);
    }
}
