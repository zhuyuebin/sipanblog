package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.BlogTagRequestDTO;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.BlogTagEntity;
import com.sipanblog.sipanblogsystem.Service.BlogTagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 博客标签 Controller
 */
@RestController
@RequestMapping("/api/blog/tag")
@RequiredArgsConstructor
public class BlogTagController {

    private final BlogTagService blogTagService;

    /**
     * 创建标签
     */
    @PostMapping
  public ResponseDTO<BlogTagEntity> createTag(@Valid @RequestBody BlogTagRequestDTO requestDTO) {
       BlogTagEntity tag = blogTagService.createTag(requestDTO);
      return ResponseDTO.success("创建成功", tag);
    }

    /**
     * 更新标签
     */
    @PutMapping("/{tagId}")
  public ResponseDTO<Void> updateTag(
            @PathVariable String tagId,
            @Valid @RequestBody BlogTagRequestDTO requestDTO) {
       blogTagService.updateTag(tagId, requestDTO);
      return ResponseDTO.success("更新成功", null);
    }

    /**
     * 删除标签
     */
    @DeleteMapping("/{tagId}")
  public ResponseDTO<Void> deleteTag(@PathVariable String tagId) {
       blogTagService.deleteTag(tagId);
      return ResponseDTO.success("删除成功", null);
    }

    /**
     * 根据 ID 获取标签详情
     */
    @GetMapping("/{tagId}")
  public ResponseDTO<BlogTagEntity> getTag(@PathVariable String tagId) {
       BlogTagEntity tag = blogTagService.getTagById(tagId);
      return ResponseDTO.success(tag);
    }

    /**
     * 分页查询标签列表
     */
    @GetMapping("/list")
  public ResponseDTO<Page<BlogTagEntity>> listTags(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
       Page<BlogTagEntity> page = blogTagService.listTags(pageNum, pageSize);
      return ResponseDTO.success(page);
    }

    /**
     * 查询所有标签
     */
    @GetMapping("/all")
  public ResponseDTO<List<BlogTagEntity>> getAllTags() {
       List<BlogTagEntity> tags = blogTagService.getAllTags();
      return ResponseDTO.success(tags);
    }

    /**
     * 搜索标签（模糊查询）
     */
    @GetMapping("/search")
  public ResponseDTO<List<BlogTagEntity>> searchTags(
            @RequestParam(required = false, defaultValue = "") String keyword) {
       List<BlogTagEntity> tags = blogTagService.searchTags(keyword);
      return ResponseDTO.success(tags);
    }
}
