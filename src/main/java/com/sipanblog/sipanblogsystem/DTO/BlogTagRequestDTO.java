package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 标签创建/更新请求 DTO
 */
@Data
public class BlogTagRequestDTO {
    
    @NotBlank(message = "标签名称不能为空")
    @Size(max = 50, message = "标签名称不能超过 50 个字符")
    private String tagName;
    
    @NotBlank(message = "标签编码不能为空")
    @Size(max = 50, message = "标签编码不能超过 50 个字符")
    private String tagCode;
    
    @Size(max = 200, message = "描述不能超过 200 个字符")
    private String description;
    
    private Integer sortOrder = 0;
}
