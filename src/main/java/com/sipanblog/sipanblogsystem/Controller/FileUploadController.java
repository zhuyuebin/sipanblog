package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.Config.FileUploadConfig;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysResourceEntity;
import com.sipanblog.sipanblogsystem.Enum.BizTypeEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysResourceMapper;
import com.sipanblog.sipanblogsystem.Utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传控制器
 */
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileUploadController {

    // 允许上传的图片类型白名单
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
        "image/jpeg", "image/jpg", "image/png", "image/gif"
    );
    
    // 允许上传的文件类型白名单（包括图片和其他常见文件类型）
    private static final Set<String> ALLOWED_FILE_TYPES = Set.of(
        // 图片
        "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp",
        // 文档
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-powerpoint",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        // 文本
        "text/plain",
        "text/csv",
        "text/markdown",
        "text/x-markdown",
        "text/md",  // 某些浏览器可能使用这个
        // 压缩文件
        "application/zip",
        "application/x-zip-compressed",  // 某些浏览器可能使用这个
        "application/x-rar-compressed",
        "application/x-7z-compressed",
        "application/gzip",
        "application/x-gzip"  // 某些浏览器可能使用这个
    );

    @Autowired
    private FileUploadConfig fileUploadConfig;

    // 最大文件大小限制（5MB）
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    @Autowired
    private JwtUtil jwtUtil;
    
    @Autowired
    private SysResourceMapper sysResourceMapper;

    /**
     * 上传文件（通用，默认上传到 avatar 目录）
     */
    @PostMapping("/upload")
    public ResponseDTO<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file, Authentication authentication) {
        return uploadImage(file, authentication, "avatar");
    }

    /**
     * 上传博文图片
     */
    @PostMapping("/upload/post")
    @PreAuthorize("hasAuthority('ROLE_USER') or hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, String>> uploadPostImage(@RequestParam("file") MultipartFile file, Authentication authentication) {
        return uploadImage(file, authentication, "postPhoto");
    }
    
    /**
     * 上传博文附件（支持各种文件类型）
     */
    @PostMapping("/upload/file")
    @PreAuthorize("hasAuthority('ROLE_USER') or hasAuthority('ROLE_ADMIN')")
    public ResponseDTO<Map<String, String>> uploadPostFile(@RequestParam("file") MultipartFile file, Authentication authentication) {
        return uploadGenericFile(file, authentication, "postFile");
    }

    /**
     * 通用图片上传方法
     * @param file 上传的文件
     * @param authentication 认证信息
     * @param uploadType 上传类型："avatar" 或 "postPhoto"
     */
    private ResponseDTO<Map<String, String>> uploadImage(MultipartFile file, Authentication authentication, String uploadType) {
        System.out.println("📥 [FileUpload] 开始上传图片，类型：" + uploadType);
        System.out.println("📥 [FileUpload] 原始文件名：" + file.getOriginalFilename());
        System.out.println("📥 [FileUpload] 文件大小：" + file.getSize() + " bytes");
        System.out.println("📥 [FileUpload] 文件类型：" + file.getContentType());
        
        // 🔍 打印认证信息
        System.out.println("🔑 [FileUpload] Authentication 对象：" + authentication);
        if (authentication != null) {
            System.out.println("🔑 [FileUpload] isAuthenticated: " + authentication.isAuthenticated());
            System.out.println("🔑 [FileUpload] Principal: " + authentication.getPrincipal());
            System.out.println("🔑 [FileUpload] Authorities: " + authentication.getAuthorities());
        } else {
            System.err.println("❌ [FileUpload] ⚠️⚠️⚠️ 警告：Authentication 为 null！说明 JWT 认证失败！");
        }
        
        // 获取用户 ID
        String userId = null;
        if (authentication != null && authentication.getPrincipal() instanceof org.springframework.security.core.userdetails.User) {
            userId = ((org.springframework.security.core.userdetails.User) authentication.getPrincipal()).getUsername();
        }
        
        System.out.println("👤 [FileUpload] 用户 ID: " + userId);
                        
                // 验证用户 ID，防止路径遍历攻击
                if (userId == null || !userId.matches("^[a-zA-Z0-9]+$")) {
                    System.err.println("❌ [FileUpload] 无效的用户 ID: " + userId);
                    return ResponseDTO.error("无效的用户 ID");
                }
                
        // 验证文件
        if (file.isEmpty()) {
            return ResponseDTO.error("文件不能为空");
        }
                
        // 检查文件类型（仅允许图片）
        if (!ALLOWED_IMAGE_TYPES.contains(file.getContentType())) {
            return ResponseDTO.error("不允许上传该类型的文件，请上传图片格式（JPG、PNG、GIF）");
        }
                
        // 检查文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            return ResponseDTO.error("文件大小不能超过 5MB");
        }
                
        // 获取原始文件名
        String originalFilename = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
                
        // 获取文件扩展名（不带点）
        String fileExtension = "";
        int lastDotIndex = originalFilename.lastIndexOf('.');
        if (lastDotIndex > 0) {
            fileExtension = originalFilename.substring(lastDotIndex + 1).toLowerCase();
        }
                
        // 生成新的文件名（需要带点的扩展名）
        String newFilename = generateUniqueFilename("." + fileExtension);
                
        // 创建日期目录
        String dateDir = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        Path uploadDir = Paths.get(fileUploadConfig.getLocation(), uploadType, userId, dateDir).normalize();
        
        System.out.println("📂 [FileUpload] 上传目录：" + uploadDir.toAbsolutePath());
        System.out.println("🔧 [FileUpload] fileUploadConfig.getLocation() = " + fileUploadConfig.getLocation());
        
        try {
            // 创建目录（如果不存在）
            Files.createDirectories(uploadDir);
            System.out.println("✅ [FileUpload] 目录创建成功");
            
            // 复制文件到目标位置
            Path targetLocation = uploadDir.resolve(newFilename);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("✅ [FileUpload] 文件保存成功：" + targetLocation.toAbsolutePath());
            
            // 构建返回数据
            Map<String, String> result = new HashMap<>();
            result.put("filename", newFilename);
            result.put("originalFilename", originalFilename);
            String fileUrl;
                        if (fileUploadConfig.isUseCloudStorage()) {
                            // 使用云存储
                            fileUrl = fileUploadConfig.getCloudDomain() + "/" + uploadType + "/" + userId + "/" + dateDir + "/" + newFilename;
                        } else {
                            // 使用本地存储
                            fileUrl = fileUploadConfig.getAccessUrl() + uploadType + "/" + userId + "/" + dateDir + "/" + newFilename;
                        }
                        result.put("url", fileUrl);
            result.put("path", targetLocation.toString());
            
            // 【关键】保存文件信息到 sys_resource 表（针对 postPhoto 和 avatar 类型）
            if ("postPhoto".equals(uploadType) || "avatar".equals(uploadType)) {
                try {
                    SysResourceEntity resource = new SysResourceEntity();
                    resource.setId(UUID.randomUUID().toString().replace("-", ""));
                    resource.setResourceNo(generateResourceNo());
                    resource.setUserId(userId);
                    resource.setFileName(originalFilename);
                    resource.setFileUrl(fileUrl);
                    // 🔥 将 MIME Type 转换为简短格式
                    String shortFileType = convertToShortFileType(file.getContentType(), fileExtension);
                    resource.setFileType(shortFileType);
                    System.out.println("   - FileType (原始): " + file.getContentType());
                    System.out.println("   - FileType (转换后): " + shortFileType);
                    resource.setFileSize(file.getSize());
                    // 根据上传类型设置业务类型
                    if ("avatar".equals(uploadType)) {
                        resource.setBizType(BizTypeEnum.USER_AVATAR);
                    } else {
                        resource.setBizType(BizTypeEnum.BLOG_POST_IMAGE);
                    }
                    // 🔥 设置审核状态（默认为待审核）
                    resource.setAuditStatus(1); // 1-待审核
                    // 设置默认值
                    resource.setWidth(0);
                    resource.setHeight(0);
                    resource.setDuration(0);
                    // biz_id 暂时为空，后续关联博文 ID 时再更新
                    resource.setCreateTime(LocalDateTime.now());
                    resource.setDeleted(0);
                    
                    System.out.println("💾 [FileUpload] 准备保存资源记录...");
                    int insertResult = sysResourceMapper.insert(resource);
                    System.out.println("💾 [FileUpload] 插入结果: " + insertResult + " 行");
                    
                    if (insertResult > 0) {
                        System.out.println("✅ [FileUpload] 文件信息已成功保存到 sys_resource 表");
                        System.out.println("   - ResourceID: " + resource.getId());
                        System.out.println("   - FileURL: " + fileUrl);
                        System.out.println("   - UserID: " + userId);
                        System.out.println("   - BizType: " + resource.getBizType());
                        System.out.println("   - AuditStatus: " + resource.getAuditStatus());
                    } else {
                        System.err.println("❌ [FileUpload] ⚠️ 插入数据库返回 0 行，可能保存失败！");
                    }
                } catch (Exception e) {
                    System.err.println("❌ [FileUpload] 保存文件信息到数据库失败：" + e.getMessage());
                    System.err.println("❌ [FileUpload] 异常类型：" + e.getClass().getName());
                    e.printStackTrace();
                    // 不返回错误，避免影响上传流程
                }
            } else {
                System.out.println("ℹ️ [FileUpload] 非 postPhoto/avatar 类型，跳过保存到 sys_resource 表");
            }
            
            System.out.println("🌐 [FileUpload] 返回 URL: " + fileUrl);
            System.out.println("✅ [FileUpload] 上传成功，返回结果：" + result);
            
            return ResponseDTO.<Map<String, String>>success("文件上传成功", result);
        } catch (IOException ex) {
            System.err.println("❌ [FileUpload] 上传失败：" + ex.getMessage());
            ex.printStackTrace();
            return ResponseDTO.error("文件上传失败：" + ex.getMessage());
        }
    }
    
    /**
     * 通用文件上传方法（支持各种文件类型）
     * @param file 上传的文件
     * @param authentication 认证信息
     * @param uploadType 上传类型："postFile"
     */
    private ResponseDTO<Map<String, String>> uploadGenericFile(MultipartFile file, Authentication authentication, String uploadType) {
        System.out.println("📥 [FileUpload] 开始上传文件，类型：" + uploadType);
        System.out.println("📥 [FileUpload] 原始文件名：" + file.getOriginalFilename());
        System.out.println("📥 [FileUpload] 文件大小：" + file.getSize() + " bytes");
        System.out.println("📥 [FileUpload] 文件类型：" + file.getContentType());
        
        // 🔍 获取文件扩展名用于辅助判断
        String originalFilename = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
        String fileExtension = "";
        int lastDotIndex = originalFilename.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < originalFilename.length() - 1) {
            fileExtension = originalFilename.substring(lastDotIndex + 1).toLowerCase();
        }
        System.out.println("📥 [FileUpload] 文件扩展名：" + fileExtension);
        
        // 获取用户 ID
        String userId = null;
        if (authentication != null && authentication.getPrincipal() instanceof org.springframework.security.core.userdetails.User) {
            userId = ((org.springframework.security.core.userdetails.User) authentication.getPrincipal()).getUsername();
        }
        
        System.out.println("👤 [FileUpload] 用户 ID: " + userId);
        
        // 验证用户 ID，防止路径遍历攻击
        if (userId == null || !userId.matches("^[a-zA-Z0-9]+$")) {
            System.err.println("❌ [FileUpload] 无效的用户 ID: " + userId);
            return ResponseDTO.error("无效的用户 ID");
        }
        
        // 验证文件
        if (file.isEmpty()) {
            System.err.println("❌ [FileUpload] 文件为空！");
            return ResponseDTO.error("文件不能为空");
        }
        
        // 🔥 检查文件类型（优先使用 Content-Type，如果为空则使用扩展名）
        String contentType = file.getContentType();
        boolean isAllowedType = false;
        
        if (contentType != null && ALLOWED_FILE_TYPES.contains(contentType)) {
            isAllowedType = true;
            System.out.println("✅ [FileUpload] 文件类型验证通过（Content-Type）：" + contentType);
        } else if (contentType == null || contentType.isEmpty()) {
            // 如果 Content-Type 为空，尝试根据扩展名判断
            System.out.println("⚠️ [FileUpload] Content-Type 为空，尝试根据扩展名判断...");
            isAllowedType = isAllowedExtension(fileExtension);
            if (isAllowedType) {
                System.out.println("✅ [FileUpload] 文件扩展名验证通过：." + fileExtension);
            }
        } else {
            System.err.println("❌ [FileUpload] 不允许的文件类型：" + contentType);
            System.err.println("   允许的類型列表：" + ALLOWED_FILE_TYPES);
            return ResponseDTO.error("不允许上传该类型的文件");
        }
        
        if (!isAllowedType) {
            System.err.println("❌ [FileUpload] 文件扩展名不被允许：." + fileExtension);
            return ResponseDTO.error("不允许上传该类型的文件");
        }
        
        // 检查文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            return ResponseDTO.error("文件大小不能超过 5MB");
        }
        
        // 生成新的文件名（使用之前提取的 fileExtension）
        String newFilename = generateUniqueFilename("." + fileExtension);
        
        // 创建日期目录
        String dateDir = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        Path uploadDir = Paths.get(fileUploadConfig.getLocation(), uploadType, userId, dateDir).normalize();
        
        System.out.println("📂 [FileUpload] 上传目录：" + uploadDir.toAbsolutePath());
        
        try {
            // 创建目录（如果不存在）
            Files.createDirectories(uploadDir);
            System.out.println("✅ [FileUpload] 目录创建成功");
            
            // 复制文件到目标位置
            Path targetLocation = uploadDir.resolve(newFilename);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("✅ [FileUpload] 文件保存成功：" + targetLocation.toAbsolutePath());
            
            // 构建返回数据
            Map<String, String> result = new HashMap<>();
            result.put("filename", newFilename);
            result.put("originalFilename", originalFilename);
            String fileUrl;
            if (fileUploadConfig.isUseCloudStorage()) {
                // 使用云存储
                fileUrl = fileUploadConfig.getCloudDomain() + "/" + uploadType + "/" + userId + "/" + dateDir + "/" + newFilename;
            } else {
                // 使用本地存储
                fileUrl = fileUploadConfig.getAccessUrl() + uploadType + "/" + userId + "/" + dateDir + "/" + newFilename;
            }
            result.put("url", fileUrl);
            result.put("path", targetLocation.toString());
            
            // 【关键】保存文件信息到 sys_resource 表
            try {
                SysResourceEntity resource = new SysResourceEntity();
                resource.setId(UUID.randomUUID().toString().replace("-", ""));
                resource.setResourceNo(generateResourceNo());
                resource.setUserId(userId);
                resource.setFileName(originalFilename);
                resource.setFileUrl(fileUrl);
                // 🔥 将 MIME Type 转换为简短格式，避免超出数据库字段长度限制
                String shortFileType = convertToShortFileType(contentType, fileExtension);
                resource.setFileType(shortFileType);
                System.out.println("   - FileType (原始): " + contentType);
                System.out.println("   - FileType (转换后): " + shortFileType);
                resource.setFileSize(file.getSize());
                // 设置为博文附件类型
                resource.setBizType(BizTypeEnum.BLOG_POST_FILE);
                // 🔥 设置审核状态（默认为待审核）
                resource.setAuditStatus(1); // 1-待审核
                // 设置默认值
                resource.setWidth(0);
                resource.setHeight(0);
                resource.setDuration(0);
                // biz_id 暂时为空，后续关联博文 ID 时再更新
                resource.setCreateTime(LocalDateTime.now());
                resource.setDeleted(0);
                
                System.out.println("💾 [FileUpload] 准备保存资源记录...");
                System.out.println("   - ResourceID: " + resource.getId());
                System.out.println("   - ResourceNo: " + resource.getResourceNo());
                System.out.println("   - UserID: " + resource.getUserId());
                System.out.println("   - FileName: " + resource.getFileName());
                System.out.println("   - FileURL: " + resource.getFileUrl());
                System.out.println("   - FileType: " + resource.getFileType());
                System.out.println("   - FileSize: " + resource.getFileSize());
                System.out.println("   - BizType: " + resource.getBizType());
                System.out.println("   - AuditStatus: " + resource.getAuditStatus());
                
                System.out.println("🔥 [FileUpload] 即将执行 insert...");
                int insertResult = sysResourceMapper.insert(resource);
                System.out.println("🔥 [FileUpload] insert 执行完成，结果: " + insertResult);
                System.out.println("💾 [FileUpload] 插入结果: " + insertResult + " 行");
                
                if (insertResult > 0) {
                    System.out.println("✅ [FileUpload] 文件信息已成功保存到 sys_resource 表");
                } else {
                    System.err.println("❌ [FileUpload] ⚠️ 插入数据库返回 0 行，可能保存失败！");
                }
            } catch (Exception e) {
                System.err.println("❌ [FileUpload] ❗❗❗ 保存文件信息到数据库失败！");
                System.err.println("   - 异常消息：" + e.getMessage());
                System.err.println("   - 异常类型：" + e.getClass().getName());
                System.err.println("   - 异常原因：" + (e.getCause() != null ? e.getCause().getMessage() : "无"));
                e.printStackTrace();
                // 不返回错误，避免影响上传流程
            }
            
            System.out.println("🌐 [FileUpload] 返回 URL: " + fileUrl);
            System.out.println("✅ [FileUpload] 上传成功，返回结果：" + result);
            
            return ResponseDTO.<Map<String, String>>success("文件上传成功", result);
        } catch (IOException ex) {
            System.err.println("❌ [FileUpload] 上传失败：" + ex.getMessage());
            ex.printStackTrace();
            return ResponseDTO.error("文件上传失败：" + ex.getMessage());
        }
    }
    
    /**
     * 下载文件
     */
    @PreAuthorize("hasAuthority('ROLE_USER') or hasAuthority('ROLE_ADMIN')")
    @GetMapping("/download/{filename:.+}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String filename, Authentication authentication) {
        try {
            // 解析 URL 中的路径
            // 获取当前用户 ID
                    String userId = ((org.springframework.security.core.userdetails.User) authentication.getPrincipal()).getUsername();
                        
                    // 验证用户权限，确保只能访问自己的文件（支持 avatar 和 postPhoto 两种类型）
                    boolean isAvatar = filename.startsWith("avatar/" + userId + "/");
                    boolean isPostPhoto = filename.startsWith("postPhoto/" + userId + "/");
                        
                    if (!isAvatar && !isPostPhoto) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
                    }
                        
                    Path filePath = Paths.get(fileUploadConfig.getLocation()).resolve(filename).normalize();
            Resource resource = new UrlResource(filePath.toUri());
    
            if (resource.exists()) {
                return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (MalformedURLException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * 生成唯一文件名
     */
    private String generateUniqueFilename(String extension) {
        return UUID.randomUUID().toString().replace("-", "") + extension;
    }
    
    /**
     * 🔥 根据文件扩展名判断是否允许上传
     */
    private boolean isAllowedExtension(String extension) {
        if (extension == null || extension.isEmpty()) {
            return false;
        }
        
        // 定义允许的扩展名列表
        Set<String> allowedExtensions = Set.of(
            // 图片
            "jpg", "jpeg", "png", "gif", "webp",
            // 文档
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            // 文本
            "txt", "csv", "md",
            // 压缩文件
            "zip", "rar", "7z", "gz"
        );
        
        return allowedExtensions.contains(extension.toLowerCase());
    }
    
    /**
     * 🔥 将 MIME Type 转换为简短的文件类型标识
     * 例如：application/vnd.openxmlformats-officedocument.wordprocessingml.document -> file/docx
     */
    private String convertToShortFileType(String contentType, String fileExtension) {
        if (contentType == null || contentType.isEmpty()) {
            return "file/" + fileExtension;
        }
        
        // 图片类型保持原样（较短）
        if (contentType.startsWith("image/")) {
            return contentType;
        }
        
        // 根据扩展名转换为简短格式
        switch (fileExtension.toLowerCase()) {
            case "pdf":
                return "file/pdf";
            case "doc":
                return "file/doc";
            case "docx":
                return "file/docx";
            case "xls":
                return "file/xls";
            case "xlsx":
                return "file/xlsx";
            case "ppt":
                return "file/ppt";
            case "pptx":
                return "file/pptx";
            case "txt":
                return "file/txt";
            case "csv":
                return "file/csv";
            case "md":
                return "file/md";
            case "zip":
                return "file/zip";
            case "rar":
                return "file/rar";
            case "7z":
                return "file/7z";
            case "gz":
                return "file/gz";
            case "webp":
                return "image/webp";
            default:
                // 如果无法识别，使用 file/extension 格式
                return "file/" + fileExtension;
        }
    }
    
    /**
     * 生成资源编号
     * 格式：RES + 年月日时分秒 + 6 位随机数
     */
    private String generateResourceNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String randomStr = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        return "RES" + timestamp + randomStr;
    }
}