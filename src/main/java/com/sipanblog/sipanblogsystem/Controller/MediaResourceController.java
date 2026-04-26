package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysAuthIndexEntity;
import com.sipanblog.sipanblogsystem.Entity.SysResourceEntity;
import com.sipanblog.sipanblogsystem.Enum.BizTypeEnum;
import com.sipanblog.sipanblogsystem.Enum.ResourceAuditStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysResourceMapper;
import com.sipanblog.sipanblogsystem.Service.NotificationService;
import com.sipanblog.sipanblogsystem.Service.OfficeFileService;
import com.sipanblog.sipanblogsystem.Service.EnhancedOfficeFileService;
import com.sipanblog.sipanblogsystem.Service.SysResourceService;
import com.sipanblog.sipanblogsystem.Service.UserService;
import com.sipanblog.sipanblogsystem.Config.FileUploadConfig;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 多媒体资源管理控制器
 */
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaResourceController {

    private final SysResourceMapper sysResourceMapper;
    private final SysResourceService sysResourceService;
    private final NotificationService notificationService;
    private final UserService userService;
    private final OfficeFileService officeFileService;
    private final EnhancedOfficeFileService enhancedOfficeFileService;
    private final FileUploadConfig fileUploadConfig;

    /**
     * 分页查询图片资源列表（支持按审核状态筛选）
     */
    @GetMapping("/images")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, Object>> getImageList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String fileName,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) Integer bizType,
            @RequestParam(required = false) Integer auditStatus
    ) {
        Page<SysResourceEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 只查询图片类型的资源
        wrapper.like(SysResourceEntity::getFileType, "image");
        
        // 按文件名模糊搜索
        if (fileName != null && !fileName.isEmpty()) {
            wrapper.like(SysResourceEntity::getFileName, fileName);
        }
        
        // 按用户ID筛选
        if (userId != null && !userId.isEmpty()) {
            wrapper.eq(SysResourceEntity::getUserId, userId);
        }
        
        // 按业务类型筛选
        if (bizType != null) {
            wrapper.eq(SysResourceEntity::getBizType, BizTypeEnum.values()[bizType - 1]);
        }
        
        // 按审核状态筛选
        if (auditStatus != null) {
            wrapper.eq(SysResourceEntity::getAuditStatus, auditStatus);
        }
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(SysResourceEntity::getCreateTime);
        
        Page<SysResourceEntity> resultPage = sysResourceMapper.selectPage(page, wrapper);
        
        // 将枚举类型的 bizType 转换为数字,方便前端处理
        List<Map<String, Object>> records = resultPage.getRecords().stream().map(resource -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", resource.getId());
            map.put("resourceNo", resource.getResourceNo());
            map.put("userId", resource.getUserId());
            map.put("fileName", resource.getFileName());
            map.put("fileUrl", resource.getFileUrl());
            map.put("fileType", resource.getFileType());
            map.put("fileSize", resource.getFileSize());
            map.put("width", resource.getWidth());
            map.put("height", resource.getHeight());
            map.put("duration", resource.getDuration());
            // 关键:将枚举转换为数字值
            map.put("bizType", resource.getBizType() != null ? resource.getBizType().getValue() : 1);
            map.put("createTime", resource.getCreateTime());
            // 添加审核相关字段
            map.put("auditStatus", resource.getAuditStatus() != null ? resource.getAuditStatus() : 1);
            map.put("auditTime", resource.getAuditTime());
            map.put("auditorId", resource.getAuditorId());
            map.put("auditRemark", resource.getAuditRemark());
            return map;
        }).collect(java.util.stream.Collectors.toList());
        
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", resultPage.getTotal());
        result.put("current", resultPage.getCurrent());
        result.put("size", resultPage.getSize());
        
        return ResponseDTO.success(result);
    }

    /**
     * 获取图片资源详情
     */
    @GetMapping("/images/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<SysResourceEntity> getImageDetail(@PathVariable String id) {
        SysResourceEntity resource = sysResourceMapper.selectById(id);
        if (resource == null) {
            return ResponseDTO.error("资源不存在");
        }
        return ResponseDTO.success(resource);
    }

    /**
     * 删除图片资源
     */
    @DeleteMapping("/images/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Void> deleteImage(@PathVariable String id) {
        SysResourceEntity resource = sysResourceMapper.selectById(id);
        if (resource == null) {
            return ResponseDTO.error("资源不存在");
        }
        
        int result = sysResourceMapper.deleteById(id);
        if (result > 0) {
            // TODO: 同时删除物理文件
            System.out.println("🗑️ [MediaResource] 删除图片资源: " + id);
            return ResponseDTO.success(null);
        } else {
            return ResponseDTO.error("删除失败");
        }
    }

    /**
     * 批量删除图片资源
     */
    @PostMapping("/images/batch-delete")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Void> batchDeleteImages(@RequestBody List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResponseDTO.error("请选择要删除的资源");
        }
        
        int result = sysResourceMapper.deleteBatchIds(ids);
        if (result > 0) {
            System.out.println("🗑️ [MediaResource] 批量删除图片资源，数量: " + result);
            // TODO: 同时删除物理文件
            return ResponseDTO.success(null);
        } else {
            return ResponseDTO.error("删除失败");
        }
    }

    /**
     * 分页查询文件资源列表（支持按审核状态筛选）
     */
    @GetMapping("/files")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, Object>> getFileList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String fileName,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) Integer bizType,
            @RequestParam(required = false) Integer auditStatus
    ) {
        Page<SysResourceEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 只查询非图片类型的文件资源
        wrapper.notLike(SysResourceEntity::getFileType, "image");
        
        // 按文件名模糊搜索
        if (fileName != null && !fileName.isEmpty()) {
            wrapper.like(SysResourceEntity::getFileName, fileName);
        }
        
        // 按用户ID筛选
        if (userId != null && !userId.isEmpty()) {
            wrapper.eq(SysResourceEntity::getUserId, userId);
        }
        
        // 按业务类型筛选
        if (bizType != null) {
            wrapper.eq(SysResourceEntity::getBizType, BizTypeEnum.values()[bizType - 1]);
        }
        
        // 按审核状态筛选
        if (auditStatus != null) {
            wrapper.eq(SysResourceEntity::getAuditStatus, auditStatus);
        }
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(SysResourceEntity::getCreateTime);
        
        Page<SysResourceEntity> resultPage = sysResourceMapper.selectPage(page, wrapper);
        
        // 将枚举类型的 bizType 转换为数字,方便前端处理
        List<Map<String, Object>> records = resultPage.getRecords().stream().map(resource -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", resource.getId());
            map.put("resourceNo", resource.getResourceNo());
            map.put("userId", resource.getUserId());
            map.put("fileName", resource.getFileName());
            map.put("fileUrl", resource.getFileUrl());
            map.put("fileType", resource.getFileType());
            map.put("fileSize", resource.getFileSize());
            map.put("width", resource.getWidth());
            map.put("height", resource.getHeight());
            map.put("duration", resource.getDuration());
            // 关键:将枚举转换为数字值
            map.put("bizType", resource.getBizType() != null ? resource.getBizType().getValue() : 1);
            map.put("createTime", resource.getCreateTime());
            // 添加审核相关字段
            map.put("auditStatus", resource.getAuditStatus() != null ? resource.getAuditStatus() : 1);
            map.put("auditTime", resource.getAuditTime());
            map.put("auditorId", resource.getAuditorId());
            map.put("auditRemark", resource.getAuditRemark());
            return map;
        }).collect(java.util.stream.Collectors.toList());
        
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", resultPage.getTotal());
        result.put("current", resultPage.getCurrent());
        result.put("size", resultPage.getSize());
        
        return ResponseDTO.success(result);
    }

    /**
     * 获取文件资源统计信息
     */
    @GetMapping("/files/statistics")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, Object>> getFileStatistics() {
        Map<String, Object> statistics = new HashMap<>();
        
        // 总文件数（不包含图片类型的文件）
        LambdaQueryWrapper<SysResourceEntity> totalWrapper = new LambdaQueryWrapper<>();
        totalWrapper.notLike(SysResourceEntity::getFileType, "image");
        long totalFiles = sysResourceMapper.selectCount(totalWrapper);
        statistics.put("totalFiles", totalFiles);
        
        // 按业务类型统计
        Map<Integer, Long> bizTypeStats = new HashMap<>();
        for (BizTypeEnum bizType : BizTypeEnum.values()) {
            LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.notLike(SysResourceEntity::getFileType, "image");
            wrapper.eq(SysResourceEntity::getBizType, bizType);
            long count = sysResourceMapper.selectCount(wrapper);
            bizTypeStats.put(bizType.getValue(), count);
        }
        statistics.put("bizTypeStats", bizTypeStats);
        
        // 总文件大小（字节）
        LambdaQueryWrapper<SysResourceEntity> sizeWrapper = new LambdaQueryWrapper<>();
        sizeWrapper.notLike(SysResourceEntity::getFileType, "image");
        List<SysResourceEntity> allFiles = sysResourceMapper.selectList(sizeWrapper);
        long totalSize = allFiles.stream()
                .mapToLong(file -> file.getFileSize() != null ? file.getFileSize() : 0)
                .sum();
        statistics.put("totalSize", totalSize);
        statistics.put("totalSizeMB", String.format("%.2f", totalSize / 1024.0 / 1024.0));
        
        // 按审核状态统计
        Map<Integer, Long> auditStatusStats = new HashMap<>();
        for (ResourceAuditStatusEnum status : ResourceAuditStatusEnum.values()) {
            LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.notLike(SysResourceEntity::getFileType, "image");
            wrapper.eq(SysResourceEntity::getAuditStatus, status.getValue());
            long count = sysResourceMapper.selectCount(wrapper);
            auditStatusStats.put(status.getValue(), count);
        }
        statistics.put("auditStatusStats", auditStatusStats);
        
        return ResponseDTO.success(statistics);
    }

    /**
     * 获取文件资源详情
     */
    @GetMapping("/files/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<SysResourceEntity> getFileDetail(@PathVariable String id) {
        SysResourceEntity resource = sysResourceMapper.selectById(id);
        if (resource == null) {
            return ResponseDTO.error("资源不存在");
        }
        return ResponseDTO.success(resource);
    }

    /**
     * 获取文件预览信息（用于在线预览）
     */
    @GetMapping("/files/{id}/preview")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, Object>> getFilePreviewInfo(@PathVariable String id) {
        SysResourceEntity resource = sysResourceMapper.selectById(id);
        if (resource == null) {
            return ResponseDTO.error("资源不存在");
        }
        
        Map<String, Object> previewInfo = new HashMap<>();
        previewInfo.put("id", resource.getId());
        previewInfo.put("fileName", resource.getFileName());
        previewInfo.put("fileType", resource.getFileType());
        previewInfo.put("fileUrl", resource.getFileUrl());
        previewInfo.put("fileSize", resource.getFileSize());
        
        // 判断文件类型，返回预览方式
        String fileType = resource.getFileType();
        String fileExtension = getFileExtensionFromType(fileType);
        
        previewInfo.put("fileExtension", fileExtension);
        previewInfo.put("previewType", getPreviewType(fileExtension));
        previewInfo.put("canPreview", canPreview(fileExtension));
        
        return ResponseDTO.success(previewInfo);
    }
    
    /**
     * 将 Office 文件转换为 HTML（本地预览，无需联网）- 通过 ID
     */
    @GetMapping("/files/{id}/convert-to-html")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, Object>> convertOfficeToHtml(@PathVariable String id) {
        try {
            SysResourceEntity resource = sysResourceMapper.selectById(id);
            if (resource == null) {
                return ResponseDTO.error("资源不存在");
            }
            
            String fileType = resource.getFileType();
            String fileExtension = getFileExtensionFromType(fileType);
            
            // 检查是否支持转换
            if (!isOfficeFile(fileExtension)) {
                return ResponseDTO.error("不支持的 Office 文件格式: " + fileExtension);
            }
            
            // 读取文件并转换 - 需要将 URL 路径转换为文件系统路径
            String fileUrl = resource.getFileUrl();
            
            // 处理文件路径（去掉 /files/ 前缀）
            String actualPath = fileUrl;
            if (fileUrl.startsWith("/files/")) {
                actualPath = fileUrl.substring(7);
            }
            
            // 使用配置文件中的上传路径
            String uploadLocation = fileUploadConfig.getLocation();
            // 确保路径以分隔符结尾
            if (!uploadLocation.endsWith("/") && !uploadLocation.endsWith("\\")) {
                uploadLocation += "/";
            }
            String fullPath = uploadLocation + actualPath.replace("/", java.io.File.separator);
            
            java.io.File file = new java.io.File(fullPath);
            if (!file.exists()) {
                System.err.println("❌ [文件转换] 文件不存在: " + fullPath);
                System.err.println("❌ [文件转换] 原始URL: " + fileUrl);
                System.err.println("❌ [文件转换] 上传根目录: " + uploadLocation);
                return ResponseDTO.error("文件不存在: " + fullPath);
            }
            
            String htmlContent;
            try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
                // 优先使用增强版 LibreOffice 转换
                try {
                    switch (fileExtension.toLowerCase()) {
                        case "doc":
                        case "docx":
                            htmlContent = enhancedOfficeFileService.convertWordToHtml(fis, resource.getFileName());
                            break;
                        case "xls":
                        case "xlsx":
                            htmlContent = enhancedOfficeFileService.convertExcelToHtml(fis, resource.getFileName());
                            break;
                        case "ppt":
                        case "pptx":
                            htmlContent = enhancedOfficeFileService.convertPptToHtml(fis, resource.getFileName());
                            break;
                        default:
                            return ResponseDTO.error("不支持的文件格式");
                    }
                    System.out.println("✅ [文件转换] 使用 LibreOffice 高质量转换成功");
                } catch (Exception e) {
                    System.err.println("⚠️ [文件转换] LibreOffice 转换失败: " + e.getMessage());
                    System.err.println("⚠️ [文件转换] 回退到 Apache POI 转换方案");
                    
                    // 重新创建输入流（因为之前的流已经被读取）
                    try (java.io.FileInputStream fis2 = new java.io.FileInputStream(file)) {
                        switch (fileExtension.toLowerCase()) {
                            case "doc":
                            case "docx":
                                htmlContent = officeFileService.convertWordToHtml(fis2, resource.getFileName());
                                break;
                            case "xls":
                            case "xlsx":
                                htmlContent = officeFileService.convertExcelToHtml(fis2, resource.getFileName());
                                break;
                            case "ppt":
                            case "pptx":
                                htmlContent = officeFileService.convertPptToHtml(fis2, resource.getFileName());
                                break;
                            default:
                                return ResponseDTO.error("不支持的文件格式");
                        }
                    }
                }
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("htmlContent", htmlContent);
            result.put("fileName", resource.getFileName());
            result.put("fileExtension", fileExtension);
            
            return ResponseDTO.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDTO.error("文件转换失败: " + e.getMessage());
        }
    }
    
    /**
     * 将 Office 文件转换为 HTML（本地预览，无需联网）- 通过文件路径（公开接口）
     */
    @PostMapping("/files/convert-to-html-by-path")
    public ResponseDTO<Map<String, Object>> convertOfficeToHtmlByPath(@RequestBody Map<String, String> request) {
        try {
            String filePath = request.get("filePath");
            String fileName = request.get("fileName");
            
            if (filePath == null || fileName == null) {
                return ResponseDTO.error("缺少必要参数");
            }
            
            // 提取文件扩展名
            String fileExtension = "";
            int dotIndex = fileName.lastIndexOf(".");
            if (dotIndex > 0) {
                fileExtension = fileName.substring(dotIndex + 1).toLowerCase();
            }
            
            // 检查是否支持转换
            if (!isOfficeFile(fileExtension)) {
                return ResponseDTO.error("不支持的 Office 文件格式: " + fileExtension);
            }
            
            // 处理文件路径（去掉 /files/ 前缀）
            String actualPath = filePath;
            if (filePath.startsWith("/files/")) {
                actualPath = filePath.substring(7);
            }
            
            // 使用配置文件中的上传路径
            String uploadLocation = fileUploadConfig.getLocation();
            // 确保路径以分隔符结尾
            if (!uploadLocation.endsWith("/") && !uploadLocation.endsWith("\\")) {
                uploadLocation += "/";
            }
            String fullPath = uploadLocation + actualPath.replace("/", java.io.File.separator);
            
            java.io.File file = new java.io.File(fullPath);
            if (!file.exists()) {
                System.err.println("❌ [文件转换] 文件不存在: " + fullPath);
                System.err.println("❌ [文件转换] 原始URL: " + filePath);
                return ResponseDTO.error("文件不存在: " + fullPath);
            }
            
            String htmlContent;
            try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
                // 优先使用增强版 LibreOffice 转换
                try {
                    switch (fileExtension.toLowerCase()) {
                        case "doc":
                        case "docx":
                            htmlContent = enhancedOfficeFileService.convertWordToHtml(fis, fileName);
                            break;
                        case "xls":
                        case "xlsx":
                            htmlContent = enhancedOfficeFileService.convertExcelToHtml(fis, fileName);
                            break;
                        case "ppt":
                        case "pptx":
                            htmlContent = enhancedOfficeFileService.convertPptToHtml(fis, fileName);
                            break;
                        default:
                            return ResponseDTO.error("不支持的文件格式");
                    }
                    System.out.println("✅ [文件转换] 使用 LibreOffice 高质量转换成功");
                } catch (Exception e) {
                    System.err.println("⚠️ [文件转换] LibreOffice 转换失败: " + e.getMessage());
                    System.err.println("⚠️ [文件转换] 回退到 Apache POI 转换方案");
                    
                    // 重新创建输入流（因为之前的流已经被读取）
                    try (java.io.FileInputStream fis2 = new java.io.FileInputStream(file)) {
                        switch (fileExtension.toLowerCase()) {
                            case "doc":
                            case "docx":
                                htmlContent = officeFileService.convertWordToHtml(fis2, fileName);
                                break;
                            case "xls":
                            case "xlsx":
                                htmlContent = officeFileService.convertExcelToHtml(fis2, fileName);
                                break;
                            case "ppt":
                            case "pptx":
                                htmlContent = officeFileService.convertPptToHtml(fis2, fileName);
                                break;
                            default:
                                return ResponseDTO.error("不支持的文件格式");
                        }
                    }
                }
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("htmlContent", htmlContent);
            result.put("fileName", fileName);
            result.put("fileExtension", fileExtension);
            
            return ResponseDTO.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDTO.error("文件转换失败: " + e.getMessage());
        }
    }
    
    /**
     * 从文件类型中提取扩展名
     */
    private String getFileExtensionFromType(String fileType) {
        if (fileType == null || fileType.isEmpty()) {
            return "";
        }
        
        // 支持简短格式：file/docx, image/jpeg
        if (fileType.startsWith("file/")) {
            return fileType.substring(5).toLowerCase();
        }
        
        // MIME Type 格式：application/pdf
        int slashIndex = fileType.lastIndexOf('/');
        if (slashIndex >= 0 && slashIndex < fileType.length() - 1) {
            String subType = fileType.substring(slashIndex + 1).toLowerCase();
            // 🔥 特殊处理 text/plain -> txt
            String mainType = fileType.substring(0, slashIndex).toLowerCase();
            if (mainType.equals("text") && subType.equals("plain")) return "txt";
            if (mainType.equals("text") && subType.equals("csv")) return "csv";
            // 处理特殊情况
            if (subType.contains("wordprocessingml.document")) return "docx";
            if (subType.contains("spreadsheetml.sheet")) return "xlsx";
            if (subType.contains("presentationml.presentation")) return "pptx";
            if (subType.equals("msword")) return "doc";
            if (subType.equals("vnd.ms-excel")) return "xls";
            if (subType.equals("vnd.ms-powerpoint")) return "ppt";
            return subType;
        }
        
        return fileType.toLowerCase();
    }
    
    /**
     * 获取预览类型
     */
    private String getPreviewType(String extension) {
        if (extension == null) return "download";
        
        switch (extension.toLowerCase()) {
            case "pdf":
                return "pdf";
            case "txt":
            case "text":
            case "csv":
                return "text";
            case "doc":
            case "docx":
                return "office";
            case "xls":
            case "xlsx":
                return "office";
            case "ppt":
            case "pptx":
                return "office";
            default:
                return "download";
        }
    }
    
    /**
     * 判断是否支持预览
     */
    private boolean canPreview(String extension) {
        if (extension == null) return false;
        
        String ext = extension.toLowerCase();
        return ext.equals("pdf") || 
               ext.equals("txt") || ext.equals("text") || ext.equals("csv") ||
               ext.equals("doc") || ext.equals("docx") ||
               ext.equals("xls") || ext.equals("xlsx") ||
               ext.equals("ppt") || ext.equals("pptx");
    }
    
    /**
     * 判断是否为 Office 文件
     */
    private boolean isOfficeFile(String extension) {
        if (extension == null) return false;
        
        String ext = extension.toLowerCase();
        return ext.equals("doc") || ext.equals("docx") ||
               ext.equals("xls") || ext.equals("xlsx") ||
               ext.equals("ppt") || ext.equals("pptx");
    }

    /**
     * 删除文件资源
     */
    @DeleteMapping("/files/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Void> deleteFile(@PathVariable String id) {
        SysResourceEntity resource = sysResourceMapper.selectById(id);
        if (resource == null) {
            return ResponseDTO.error("资源不存在");
        }
        
        int result = sysResourceMapper.deleteById(id);
        if (result > 0) {
            // TODO: 同时删除物理文件
            System.out.println("🗑️ [MediaResource] 删除文件资源: " + id);
            return ResponseDTO.success(null);
        } else {
            return ResponseDTO.error("删除失败");
        }
    }

    /**
     * 批量删除文件资源
     */
    @PostMapping("/files/batch-delete")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Void> batchDeleteFiles(@RequestBody List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResponseDTO.error("请选择要删除的资源");
        }
        
        int result = sysResourceMapper.deleteBatchIds(ids);
        if (result > 0) {
            System.out.println("🗑️ [MediaResource] 批量删除文件资源，数量: " + result);
            // TODO: 同时删除物理文件
            return ResponseDTO.success(null);
        } else {
            return ResponseDTO.error("删除失败");
        }
    }

    /**
     * 获取图片资源统计信息
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, Object>> getStatistics() {
        Map<String, Object> statistics = new HashMap<>();
        
        // 总图片数（包含所有类型的图片）
        LambdaQueryWrapper<SysResourceEntity> totalWrapper = new LambdaQueryWrapper<>();
        totalWrapper.like(SysResourceEntity::getFileType, "image");
        long totalImages = sysResourceMapper.selectCount(totalWrapper);
        statistics.put("totalImages", totalImages);
        
        // 按业务类型统计
        Map<Integer, Long> bizTypeStats = new HashMap<>();
        for (BizTypeEnum bizType : BizTypeEnum.values()) {
            LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.like(SysResourceEntity::getFileType, "image");
            wrapper.eq(SysResourceEntity::getBizType, bizType);
            long count = sysResourceMapper.selectCount(wrapper);
            bizTypeStats.put(bizType.getValue(), count);
        }
        statistics.put("bizTypeStats", bizTypeStats);
        
        // 总文件大小（字节）
        LambdaQueryWrapper<SysResourceEntity> sizeWrapper = new LambdaQueryWrapper<>();
        sizeWrapper.like(SysResourceEntity::getFileType, "image");
        List<SysResourceEntity> allImages = sysResourceMapper.selectList(sizeWrapper);
        long totalSize = allImages.stream()
                .mapToLong(img -> img.getFileSize() != null ? img.getFileSize() : 0)
                .sum();
        statistics.put("totalSize", totalSize);
        statistics.put("totalSizeMB", String.format("%.2f", totalSize / 1024.0 / 1024.0));
        
        // 按审核状态统计
        Map<Integer, Long> auditStatusStats = new HashMap<>();
        for (ResourceAuditStatusEnum status : ResourceAuditStatusEnum.values()) {
            LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.like(SysResourceEntity::getFileType, "image");
            wrapper.eq(SysResourceEntity::getAuditStatus, status.getValue());
            long count = sysResourceMapper.selectCount(wrapper);
            auditStatusStats.put(status.getValue(), count);
        }
        statistics.put("auditStatusStats", auditStatusStats);
        
        return ResponseDTO.success(statistics);
    }

    /**
     * 获取图片资源按业务类型统计（用于 Dashboard）
     */
    @GetMapping("/dashboard/image-biztype-stats")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<List<Map<String, Object>>> getImageBizTypeStats() {
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        
        // 按业务类型统计图片资源
        for (BizTypeEnum bizType : BizTypeEnum.values()) {
            LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.like(SysResourceEntity::getFileType, "image")
                   .eq(SysResourceEntity::getBizType, bizType)
                   .eq(SysResourceEntity::getDeleted, 0);
            long count = sysResourceMapper.selectCount(wrapper);
            
            if (count > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("name", bizType.getDescription());
                item.put("value", count);
                result.add(item);
            }
        }
        
        return ResponseDTO.success(result);
    }

    /**
     * 获取文件资源按文件类型统计（用于 Dashboard）
     */
    @GetMapping("/dashboard/file-type-stats")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<List<Map<String, Object>>> getFileTypeStats() {
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        
        // 查询所有非图片类型的文件资源
        LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.notLike(SysResourceEntity::getFileType, "image")
               .eq(SysResourceEntity::getDeleted, 0);
        List<SysResourceEntity> allFiles = sysResourceMapper.selectList(wrapper);
        
        // 按文件类型分组统计
        Map<String, Long> fileTypeCountMap = new HashMap<>();
        for (SysResourceEntity file : allFiles) {
            String fileType = file.getFileType();
            if (fileType != null && !fileType.isEmpty()) {
                // 提取文件扩展名作为显示名称
                String displayName = extractFileExtension(fileType);
                fileTypeCountMap.merge(displayName, 1L, Long::sum);
            }
        }
        
        // 转换为列表格式
        for (Map.Entry<String, Long> entry : fileTypeCountMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", entry.getKey());
            item.put("value", entry.getValue());
            result.add(item);
        }
        
        // 按数量降序排序
        result.sort((a, b) -> ((Long) b.get("value")).compareTo((Long) a.get("value")));
        
        return ResponseDTO.success(result);
    }
    
    /**
     * 从文件类型字符串中提取扩展名
     * 例如：file/docx -> docx, image/jpeg -> jpeg
     */
    private String extractFileExtension(String fileType) {
        if (fileType == null || fileType.isEmpty()) {
            return "未知";
        }
        
        int slashIndex = fileType.lastIndexOf('/');
        if (slashIndex >= 0 && slashIndex < fileType.length() - 1) {
            return fileType.substring(slashIndex + 1).toUpperCase();
        }
        
        return fileType.toUpperCase();
    }

    /**
     * 审核资源（通过/拒绝）
     */
    @PostMapping("/audit/{resourceId}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Void> auditResource(
            @PathVariable String resourceId,
            @Valid @RequestBody AuditRequestDTO requestDTO,
            @AuthenticationPrincipal User principal
    ) {
        try {
            // 获取当前管理员 ID
            String auditorId = principal.getPassword(); // 从 Security Context 中获取用户 ID
            
            // 执行审核
            sysResourceService.auditResource(resourceId, requestDTO.getAuditStatus(), auditorId, requestDTO.getRemark());
            
            // 如果审核不通过，发送通知给上传用户
            if (requestDTO.getAuditStatus().equals(ResourceAuditStatusEnum.REJECTED.getValue())) {
                sendRejectionNotification(resourceId, requestDTO.getRemark());
            }
            
            return ResponseDTO.success("审核成功", null);
        } catch (Exception e) {
            return ResponseDTO.error("审核失败：" + e.getMessage());
        }
    }

    /**
     * 发送审核不通过通知给上传用户
     */
    private void sendRejectionNotification(String resourceId, String remark) {
        try {
            SysResourceEntity resource = sysResourceMapper.selectById(resourceId);
            if (resource == null) {
                return;
            }
            
            String userId = resource.getUserId();
            if (userId == null || userId.isEmpty()) {
                return;
            }
            
            // 获取用户名
            SysAuthIndexEntity user = userService.getUserById(userId);
            String username = user != null ? user.getUsername() : "未知用户";
            
            // 发送通知
            String title = "资源审核不通过";
            String content = String.format(
                "您上传的资源《%s》未通过审核。原因：%s",
                resource.getFileName(),
                remark != null && !remark.isEmpty() ? remark : "内容不符合规范"
            );
            
            notificationService.sendAuditNotification(
                userId,
                title,
                content,
                "resource_audit",
                resourceId
            );
            
            System.out.println("✅ [资源审核] 已向用户 " + username + " 发送审核不通过通知");
        } catch (Exception e) {
            System.err.println("❌ [资源审核] 发送通知失败: " + e.getMessage());
            // 不抛出异常，避免影响审核流程
        }
    }

    /**
     * 批量审核资源
     */
    @PostMapping("/audit/batch")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, Object>> batchAuditResources(
            @Valid @RequestBody BatchAuditRequestDTO requestDTO,
            @AuthenticationPrincipal User principal
    ) {
        try {
            // 获取当前管理员 ID
            String auditorId = principal.getPassword();
            
            List<String> resourceIds = requestDTO.getResourceIds();
            Integer auditStatus = requestDTO.getAuditStatus();
            String remark = requestDTO.getRemark();
            
            if (resourceIds == null || resourceIds.isEmpty()) {
                return ResponseDTO.error("请选择要审核的资源");
            }
            
            int successCount = 0;
            int failCount = 0;
            
            for (String resourceId : resourceIds) {
                try {
                    sysResourceService.auditResource(resourceId, auditStatus, auditorId, remark);
                    
                    // 如果审核不通过，发送通知给上传用户
                    if (auditStatus.equals(ResourceAuditStatusEnum.REJECTED.getValue())) {
                        sendRejectionNotification(resourceId, remark);
                    }
                    
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    System.err.println("❌ [批量审核] 资源 " + resourceId + " 审核失败: " + e.getMessage());
                }
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", successCount);
            result.put("failed", failCount);
            result.put("total", resourceIds.size());
            
            return ResponseDTO.success("批量审核完成", result);
        } catch (Exception e) {
            return ResponseDTO.error("批量审核失败：" + e.getMessage());
        }
    }

    /**
     * 审核请求 DTO
     */
    @Data
    public static class AuditRequestDTO {
        @NotBlank(message = "审核状态不能为空")
        private Integer auditStatus; // 2-通过，3-拒绝
        
        private String remark; // 审核备注（拒绝原因）
    }

    /**
     * 批量审核请求 DTO
     */
    @Data
    public static class BatchAuditRequestDTO {
        @NotNull(message = "资源ID列表不能为空")
        @NotEmpty(message = "资源ID列表不能为空")
        private List<String> resourceIds;
        
        @NotNull(message = "审核状态不能为空")
        private Integer auditStatus; // 2-通过，3-拒绝
        
        private String remark; // 审核备注（拒绝原因）
    }
}
