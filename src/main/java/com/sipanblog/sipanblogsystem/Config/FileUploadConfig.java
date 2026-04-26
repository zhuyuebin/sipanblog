package com.sipanblog.sipanblogsystem.Config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 文件上传配置类
 */
@Component
@ConfigurationProperties(prefix = "file.upload")
public class FileUploadConfig {
    
    /**
     * 上传文件的根目录
     */
    private String location = "upload-files";
    
    /**
     * 访问文件的URL前缀
     */
    private String accessUrl = "/files/";
    
    /**
     * 是否使用云存储
     */
    private boolean useCloudStorage = false;
    
    /**
     * 云存储访问域名
     */
    private String cloudDomain = "";
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location;
    }
    
    public String getAccessUrl() {
        return accessUrl;
    }
    
    public void setAccessUrl(String accessUrl) {
        this.accessUrl = accessUrl;
    }

    public boolean isUseCloudStorage() {
        return useCloudStorage;
    }

    public void setUseCloudStorage(boolean useCloudStorage) {
        this.useCloudStorage = useCloudStorage;
    }

    public String getCloudDomain() {
        return cloudDomain;
    }

    public void setCloudDomain(String cloudDomain) {
        this.cloudDomain = cloudDomain;
    }
}