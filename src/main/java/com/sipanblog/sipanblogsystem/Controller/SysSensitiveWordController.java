package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysSensitiveWordEntity;
import com.sipanblog.sipanblogsystem.Service.SysSensitiveWordService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 敏感词配置 Controller
 */
@RestController
@RequestMapping("/api/admin/sensitive-word")
@RequiredArgsConstructor
public class SysSensitiveWordController {

    private final SysSensitiveWordService sensitiveWordService;

    /**
     * 分页查询敏感词列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseDTO<Map<String, Object>> listSensitiveWords(
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String word,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer status) {
        
        Map<String, Object> result = sensitiveWordService.listSensitiveWords(pageNum, pageSize, word, category, status);
        return ResponseDTO.success(result);
    }

    /**
     * 新增敏感词
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseDTO<Void> addSensitiveWord(@RequestBody SysSensitiveWordEntity sensitiveWord) {
        sensitiveWordService.addSensitiveWord(sensitiveWord);
        return ResponseDTO.success("添加成功", null);
    }

    /**
     * 更新敏感词
     */
    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseDTO<Void> updateSensitiveWord(@RequestBody SysSensitiveWordEntity sensitiveWord) {
        sensitiveWordService.updateSensitiveWord(sensitiveWord);
        return ResponseDTO.success("更新成功", null);
    }

    /**
     * 删除敏感词
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseDTO<Void> deleteSensitiveWord(@PathVariable String id) {
        sensitiveWordService.deleteSensitiveWord(id);
        return ResponseDTO.success("删除成功", null);
    }

    /**
     * 获取敏感词详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseDTO<SysSensitiveWordEntity> getSensitiveWord(@PathVariable String id) {
        SysSensitiveWordEntity sensitiveWord = sensitiveWordService.getSensitiveWordById(id);
        return ResponseDTO.success(sensitiveWord);
    }
}