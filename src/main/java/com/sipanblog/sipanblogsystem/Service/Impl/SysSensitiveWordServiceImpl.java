package com.sipanblog.sipanblogsystem.Service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.SysSensitiveWordEntity;
import com.sipanblog.sipanblogsystem.Mapper.SysSensitiveWordMapper;
import com.sipanblog.sipanblogsystem.Service.SysSensitiveWordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 敏感词配置服务实现类
 */
@Service
@RequiredArgsConstructor
public class SysSensitiveWordServiceImpl implements SysSensitiveWordService {

    private final SysSensitiveWordMapper sensitiveWordMapper;

    @Override
    public Map<String, Object> listSensitiveWords(Integer pageNum, Integer pageSize, String word, String category, Integer status) {
        Page<SysSensitiveWordEntity> page = new Page<>(pageNum, pageSize);
        
        LambdaQueryWrapper<SysSensitiveWordEntity> queryWrapper = new LambdaQueryWrapper<>();
        
        // 模糊查询敏感词内容
        if (StringUtils.hasText(word)) {
            queryWrapper.like(SysSensitiveWordEntity::getWord, word);
        }
        
        // 精确查询分类
        if (StringUtils.hasText(category)) {
            queryWrapper.eq(SysSensitiveWordEntity::getCategory, category);
        }
        
        // 精确查询状态
        if (status != null) {
            queryWrapper.eq(SysSensitiveWordEntity::getStatus, status);
        }
        
        // 按创建时间降序排列
        queryWrapper.orderByDesc(SysSensitiveWordEntity::getCreateTime);
        
        Page<SysSensitiveWordEntity> resultPage = sensitiveWordMapper.selectPage(page, queryWrapper);
        
        Map<String, Object> result = new HashMap<>();
        result.put("records", resultPage.getRecords());
        result.put("total", resultPage.getTotal());
        result.put("pageNum", resultPage.getCurrent());
        result.put("pageSize", resultPage.getSize());
        result.put("pages", resultPage.getPages());
        
        return result;
    }

    @Override
    public void addSensitiveWord(SysSensitiveWordEntity sensitiveWord) {
        // 检查敏感词是否已存在
        LambdaQueryWrapper<SysSensitiveWordEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysSensitiveWordEntity::getWord, sensitiveWord.getWord());
        Long count = sensitiveWordMapper.selectCount(queryWrapper);
        
        if (count > 0) {
            throw new RuntimeException("敏感词已存在");
        }
        
        // 设置默认值
        if (sensitiveWord.getStatus() == null) {
            sensitiveWord.setStatus(1);
        }
        if (sensitiveWord.getRiskLevel() == null) {
            sensitiveWord.setRiskLevel(2);
        }
        if (sensitiveWord.getWeight() == null) {
            sensitiveWord.setWeight(20);
        }
        if (!StringUtils.hasText(sensitiveWord.getCategory())) {
            sensitiveWord.setCategory("general");
        }
        
        sensitiveWord.setCreateTime(LocalDateTime.now());
        sensitiveWord.setUpdateTime(LocalDateTime.now());
        
        sensitiveWordMapper.insert(sensitiveWord);
    }

    @Override
    public void updateSensitiveWord(SysSensitiveWordEntity sensitiveWord) {
        // 检查敏感词是否存在
        SysSensitiveWordEntity existingWord = sensitiveWordMapper.selectById(sensitiveWord.getId());
        if (existingWord == null) {
            throw new RuntimeException("敏感词不存在");
        }
        
        // 如果修改了敏感词内容，检查是否与其他敏感词重复
        if (StringUtils.hasText(sensitiveWord.getWord()) && 
            !sensitiveWord.getWord().equals(existingWord.getWord())) {
            LambdaQueryWrapper<SysSensitiveWordEntity> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(SysSensitiveWordEntity::getWord, sensitiveWord.getWord());
            Long count = sensitiveWordMapper.selectCount(queryWrapper);
            
            if (count > 0) {
                throw new RuntimeException("敏感词已存在");
            }
        }
        
        sensitiveWord.setUpdateTime(LocalDateTime.now());
        sensitiveWordMapper.updateById(sensitiveWord);
    }

    @Override
    public void deleteSensitiveWord(String id) {
        SysSensitiveWordEntity existingWord = sensitiveWordMapper.selectById(id);
        if (existingWord == null) {
            throw new RuntimeException("敏感词不存在");
        }
        
        sensitiveWordMapper.deleteById(id);
    }

    @Override
    public SysSensitiveWordEntity getSensitiveWordById(String id) {
        return sensitiveWordMapper.selectById(id);
    }
}