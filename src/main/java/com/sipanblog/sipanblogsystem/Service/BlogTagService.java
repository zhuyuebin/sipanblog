package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.BlogTagRequestDTO;
import com.sipanblog.sipanblogsystem.Entity.BlogTagEntity;
import com.sipanblog.sipanblogsystem.Mapper.BlogTagMapper;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 博客标签服务类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlogTagService {

    private final BlogTagMapper blogTagMapper;

    /**
     * 创建标签
     */
    @Transactional(rollbackFor = Exception.class)
   public BlogTagEntity createTag(BlogTagRequestDTO requestDTO) {
        // 检查标签编码是否已存在
        BlogTagEntity existingTag = getTagByCode(requestDTO.getTagCode());
       if (existingTag != null) {
            throw new RuntimeException("标签编码已存在");
        }

        BlogTagEntity tag = new BlogTagEntity();
        tag.setId(UuidUtil.generate());
        tag.setTagName(requestDTO.getTagName());
        tag.setTagCode(requestDTO.getTagCode());
        tag.setDescription(requestDTO.getDescription());
        tag.setSortOrder(requestDTO.getSortOrder());
        tag.setCreateTime(LocalDateTime.now());

        blogTagMapper.insert(tag);
        log.info("创建标签：{}, {}", requestDTO.getTagName(), requestDTO.getTagCode());

       return tag;
    }

    /**
     * 更新标签
     */
    @Transactional(rollbackFor = Exception.class)
   public void updateTag(String tagId, BlogTagRequestDTO requestDTO) {
        BlogTagEntity existingTag = blogTagMapper.selectById(tagId);
       if (existingTag == null) {
            throw new RuntimeException("标签不存在");
        }

        // 如果修改了标签编码，检查是否与其他标签重复
       if (!existingTag.getTagCode().equals(requestDTO.getTagCode())) {
            BlogTagEntity duplicateTag = getTagByCode(requestDTO.getTagCode());
           if (duplicateTag != null && !duplicateTag.getId().equals(tagId)) {
                throw new RuntimeException("标签编码已存在");
            }
        }

        existingTag.setTagName(requestDTO.getTagName());
        existingTag.setTagCode(requestDTO.getTagCode());
        existingTag.setDescription(requestDTO.getDescription());
        existingTag.setSortOrder(requestDTO.getSortOrder());
        existingTag.setUpdateTime(LocalDateTime.now());

        blogTagMapper.updateById(existingTag);
        log.info("更新标签：{}, {}", requestDTO.getTagName(), requestDTO.getTagCode());
    }

    /**
     * 删除标签
     */
    @Transactional(rollbackFor = Exception.class)
   public void deleteTag(String tagId) {
        BlogTagEntity existingTag = blogTagMapper.selectById(tagId);
       if (existingTag == null) {
            throw new RuntimeException("标签不存在");
        }

        blogTagMapper.deleteById(tagId);
        log.info("删除标签：{}", existingTag.getTagName());
    }

    /**
     * 根据 ID 获取标签
     */
   public BlogTagEntity getTagById(String tagId) {
       return blogTagMapper.selectById(tagId);
    }

    /**
     * 根据编码获取标签
     */
   public BlogTagEntity getTagByCode(String tagCode) {
        LambdaQueryWrapper<BlogTagEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogTagEntity::getTagCode, tagCode);
       return blogTagMapper.selectOne(wrapper);
    }

    /**
     * 分页查询标签列表
     */
   public Page<BlogTagEntity> listTags(Integer pageNum, Integer pageSize) {
        Page<BlogTagEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<BlogTagEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(BlogTagEntity::getSortOrder);
       return blogTagMapper.selectPage(page, wrapper);
    }

    /**
     * 查询所有标签
     */
   public List<BlogTagEntity> getAllTags() {
        LambdaQueryWrapper<BlogTagEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(BlogTagEntity::getSortOrder);
       return blogTagMapper.selectList(wrapper);
    }

    /**
     * 搜索标签（模糊查询）
     * @param keyword 关键词
     * @return 标签列表
     */
   public List<BlogTagEntity> searchTags(String keyword) {
        LambdaQueryWrapper<BlogTagEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 如果有关键词，进行大小写不敏感的模糊查询
        if (keyword != null && !keyword.trim().isEmpty()) {
            // 将关键词转换为小写后进行模糊查询
            String lowerKeyword = keyword.toLowerCase();
            wrapper.and(w -> w
                .like(BlogTagEntity::getTagName, lowerKeyword)
                .or()
                .like(BlogTagEntity::getTagCode, lowerKeyword)
                .or()
                .like(BlogTagEntity::getDescription, lowerKeyword)
            );
        }
        
        // 按排序字段升序排列
        wrapper.orderByAsc(BlogTagEntity::getSortOrder);
       
       return blogTagMapper.selectList(wrapper);
    }

    /**
     * 根据标签名获取或创建标签
     * @param tagName 标签名
     * @return 标签实体
     */
    @Transactional(rollbackFor = Exception.class)
   public BlogTagEntity getOrCreateTagByName(String tagName) {
        // 先尝试查找是否存在相同名称的标签
        LambdaQueryWrapper<BlogTagEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BlogTagEntity::getTagName, tagName.trim());
        BlogTagEntity existingTag = blogTagMapper.selectOne(wrapper);
        
        if (existingTag != null) {
            return existingTag;
        }
        
        // 如果不存在，创建新标签
        BlogTagEntity newTag = new BlogTagEntity();
        newTag.setId(UuidUtil.generate());
        newTag.setTagName(tagName.trim());
        // 自动生成标签编码（格式：tagName + 8 位随机数字）
        newTag.setTagCode(generateTagCode(tagName));
        newTag.setDescription("自动创建的标签");
        newTag.setSortOrder(0);
        newTag.setCreateTime(LocalDateTime.now());
        
        blogTagMapper.insert(newTag);
        log.info("自动创建标签：{}, {}", newTag.getTagName(), newTag.getTagCode());
        
        return newTag;
    }
    
    /**
     * 批量根据标签名获取或创建标签
     * @param tagNames 标签名列表
     * @return 标签 ID 列表
     */
    @Transactional(rollbackFor = Exception.class)
   public List<String> getOrCreateTagIdsByNames(List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return new java.util.ArrayList<>();
        }
        
        return tagNames.stream()
                .map(this::getOrCreateTagByName)
                .map(BlogTagEntity::getId)
                .collect(java.util.stream.Collectors.toList());
    }
    
    /**
     * 生成标签编码
     * @param tagName 标签名
     * @return 标签编码（格式：tagName + 8 位随机数字）
     */
   private String generateTagCode(String tagName) {
        // 移除特殊字符，保留字母、数字、中文、下划线
        String cleanName = tagName.replaceAll("[^a-zA-Z0-9\u4e00-\u9fa5_]", "");
        
        // 生成 8 位随机数字
        java.util.Random random = new java.util.Random();
        int randomNum = random.nextInt(100000000);
        String randomStr = String.format("%08d", randomNum);
        
        return cleanName + randomStr;
    }
}
