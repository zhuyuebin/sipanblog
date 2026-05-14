package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.SysSensitiveWordEntity;

import java.util.Map;

/**
 * 敏感词配置服务接口
 */
public interface SysSensitiveWordService {

    /**
     * 分页查询敏感词列表
     */
    Map<String, Object> listSensitiveWords(Integer pageNum, Integer pageSize, String word, String category, Integer status);

    /**
     * 新增敏感词
     */
    void addSensitiveWord(SysSensitiveWordEntity sensitiveWord);

    /**
     * 更新敏感词
     */
    void updateSensitiveWord(SysSensitiveWordEntity sensitiveWord);

    /**
     * 删除敏感词
     */
    void deleteSensitiveWord(String id);

    /**
     * 根据ID获取敏感词详情
     */
    SysSensitiveWordEntity getSensitiveWordById(String id);
}