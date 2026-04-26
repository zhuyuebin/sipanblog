package com.sipanblog.sipanblogsystem.Component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sipanblog.sipanblogsystem.Entity.*;
import com.sipanblog.sipanblogsystem.Enum.*;
import com.sipanblog.sipanblogsystem.Mapper.*;
import com.sipanblog.sipanblogsystem.Utils.PasswordEncoderUtil;
import com.sipanblog.sipanblogsystem.Utils.UuidUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

/**
 * 仪表盘数据初始化组件
 * 在应用启动时自动检查并初始化基础数据
 */
@Slf4j
@Component
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class DashboardInitializer implements CommandLineRunner {

    private final DataSource dataSource;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysAuthIndexMapper sysAuthIndexMapper;
    private final UsrAdminMapper usrAdminMapper;
    private final SysUserRoleRelMapper sysUserRoleRelMapper;
    private final SysRolePermissionRelMapper sysRolePermissionRelMapper;
    private final BlogTagMapper blogTagMapper;

    @Override
  public void run(String... args) throws Exception {
        log.info("开始初始化仪表盘基础数据...");
        
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            
            // 检查 sys_notification 表是否存在
            if (!isTableExists(metaData, "sys_notification")) {
                log.warn("表 sys_notification 不存在，开始创建...");
               createSysNotificationTable(connection);
                log.info("表 sys_notification 创建成功");
            } else {
                log.debug("表 sys_notification 已存在");
            }
            
            // 初始化角色和权限数据
            initRolesAndPermissions();
            
            // 初始化超级管理员账号
            initSuperAdmin();
            
            // 初始化博客标签
            initBlogTags();
            
            log.info("仪表盘基础数据初始化完成");
        } catch (Exception e) {
            log.error("仪表盘数据初始化失败", e);
            throw e;
        }
    }

    /**
     * 检查表是否存在
     */
    private boolean isTableExists(DatabaseMetaData metaData, String tableName) throws Exception {
        try (ResultSet rs = metaData.getTables(null, null, tableName, new String[]{"TABLE"})) {
          return rs.next();
        }
    }

    /**
     * 创建系统通知表
     */
    private void createSysNotificationTable(Connection connection) throws Exception {
        String sql = """
            CREATE TABLE `sys_notification` (
                `id` CHAR(36) NOT NULL COMMENT '主键 UUID',
                `type` TINYINT NOT NULL COMMENT '通知类型：1-系统通知，2-审核通知，3-私信，4-评论通知，5-点赞通知',
                `user_id` CHAR(36) NOT NULL COMMENT '接收用户 ID',
                `sender_id` CHAR(36) DEFAULT NULL COMMENT '发送用户 ID（系统通知为 null）',
                `title` VARCHAR(200) DEFAULT NULL COMMENT '标题',
                `content` TEXT COMMENT '内容',
                `is_read` TINYINT DEFAULT 0 COMMENT '是否已读：0-未读，1-已读',
                `biz_type` VARCHAR(50) DEFAULT NULL COMMENT '业务类型（如：realname_audit, blog_post, comment）',
                `biz_id` CHAR(36) DEFAULT NULL COMMENT '业务 ID',
                `extra_data` TEXT COMMENT '扩展数据（JSON 格式）',
                `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                `read_time` DATETIME DEFAULT NULL COMMENT '阅读时间',
                `deleted` TINYINT DEFAULT 0,
                PRIMARY KEY (`id`),
                KEY `idx_user_id` (`user_id`),
                KEY `idx_is_read` (`is_read`),
                KEY `idx_create_time` (`create_time`)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知表'
            """;
        
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /**
     * 初始化角色和权限数据
     */
    private void initRolesAndPermissions() {
        // 检查角色是否已存在
        List<SysRoleEntity> existingRoles = sysRoleMapper.selectList(null);
        if (existingRoles != null && !existingRoles.isEmpty()) {
            log.debug("角色数据已存在，跳过初始化");
          return;
        }
        
        log.info("开始初始化角色和权限数据...");
        
        try {
            // 初始化角色
           SysRoleEntity adminRole = createRole("ADMIN", "超级管理员", "拥有系统所有权限", 1);
           SysRoleEntity userRole = createRole("USER", "普通用户", "普通注册用户", 2);
           SysRoleEntity guestRole = createRole("GUEST", "访客", "未登录用户", 3);
            
            // 初始化权限/菜单
            initPermissions(adminRole, userRole);
            
            log.info("角色和权限数据初始化完成");
        } catch (Exception e) {
            log.error("初始化角色和权限失败", e);
        }
    }

    /**
     * 创建角色
     */
    private SysRoleEntity createRole(String roleCode, String roleName, String description, int sortOrder) {
       SysRoleEntity role = new SysRoleEntity();
        role.setId(UuidUtil.generate());
        role.setRoleCode(roleCode);
        role.setRoleName(roleName);
        role.setDescription(description);
        role.setSortOrder(sortOrder);
        sysRoleMapper.insert(role);
        log.debug("创建角色：{}", roleName);
      return role;
    }

    /**
     * 初始化权限
     */
    private void initPermissions(SysRoleEntity adminRole, SysRoleEntity userRole) {
        // 系统管理菜单
      SysPermissionEntity systemMenu = createPermission("system", "系统管理", 1, null, "/system", "/system", "setting", 1);
      SysPermissionEntity userMgmt = createPermission("system:user", "用户管理", 1, systemMenu.getId(), "/system/user", "/system/user", "user", 1);
      SysPermissionEntity roleMgmt = createPermission("system:role", "角色管理", 1, systemMenu.getId(), "/system/role", "/system/role", "peoples", 2);
      SysPermissionEntity permissionMgmt = createPermission("system:permission", "权限管理", 1, systemMenu.getId(), "/system/permission", "/system/permission", "lock", 3);
    SysPermissionEntity operLogMgmt = createPermission("system:operlog", "操作日志", 1, systemMenu.getId(), "/system/operlog", "/system/operlog", "form", 4);
        
        // 博客管理菜单
      SysPermissionEntity blogMenu = createPermission("blog", "博客管理", 1, null, "/blog", "/blog", "documentation", 2);
      SysPermissionEntity postMgmt = createPermission("blog:post", "文章管理", 1, blogMenu.getId(), "/blog/post", "/blog/post", "edit", 1);
      SysPermissionEntity tagMgmt = createPermission("blog:tag", "标签管理", 1, blogMenu.getId(), "/blog/tag", "/blog/tag", "tag", 2);
      SysPermissionEntity commentMgmt = createPermission("blog:comment", "评论管理", 1, blogMenu.getId(), "/blog/comment", "/blog/comment", "message", 3);
        
        // 操作按钮权限
      createPermission("system:user:add", "新增用户", 2, userMgmt.getId(), null, null, null, 1);
      createPermission("system:user:edit", "编辑用户", 2, userMgmt.getId(), null, null, null, 2);
      createPermission("system:user:delete", "删除用户", 2, userMgmt.getId(), null, null, null, 3);
    createPermission("system:operlog:delete", "删除日志", 2, operLogMgmt.getId(), null, null, null, 1);
    createPermission("system:operlog:clear", "清空日志", 2, operLogMgmt.getId(), null, null, null, 2);
      createPermission("blog:post:publish", "发布文章", 2, postMgmt.getId(), null, null, null, 1);
      createPermission("blog:post:delete", "删除文章", 2, postMgmt.getId(), null, null, null, 2);
        
        // 为 ADMIN 角色分配所有权限
        assignAllPermissionsToRole(adminRole);
        
        // 为 USER 角色分配基础权限
        assignBasicPermissionsToRole(userRole, postMgmt, tagMgmt, commentMgmt);
    }

    /**
     * 创建权限
     */
    private SysPermissionEntity createPermission(String code, String name, int type, String parentId, 
                                                  String path, String route, String icon, int sortOrder) {
       SysPermissionEntity permission= new SysPermissionEntity();
        permission.setId(UuidUtil.generate());
        permission.setPermissionCode(code);
        permission.setPermissionName(name);
        permission.setType(type);
        permission.setParentId(parentId);
        permission.setPath(path);
        permission.setRoute(route);
        permission.setIcon(icon);
        permission.setSortOrder(sortOrder);
        permission.setVisible(1);
        sysPermissionMapper.insert(permission);
        log.debug("创建权限：{}", name);
      return permission;
    }

    /**
     * 为角色分配所有权限
     */
    private void assignAllPermissionsToRole(SysRoleEntity role) {
        List<SysPermissionEntity> allPermissions = sysPermissionMapper.selectList(null);
        if (allPermissions != null) {
            for (SysPermissionEntity permission : allPermissions) {
                assignPermissionToRole(role.getId(), permission.getId());
            }
        }
    }

    /**
     * 为角色分配基础权限
     */
    private void assignBasicPermissionsToRole(SysRoleEntity role, SysPermissionEntity postMgmt, 
                                              SysPermissionEntity tagMgmt, SysPermissionEntity commentMgmt) {
        assignPermissionToRole(role.getId(), postMgmt.getId());
        assignPermissionToRole(role.getId(), tagMgmt.getId());
        assignPermissionToRole(role.getId(), commentMgmt.getId());
    }

    /**
     * 分配权限给角色
     */
    private void assignPermissionToRole(String roleId, String permissionId) {
       SysRolePermissionRelEntity rel = new SysRolePermissionRelEntity();
      rel.setId(UuidUtil.generate());
      rel.setRoleId(roleId);
      rel.setPermissionId(permissionId);
        sysRolePermissionRelMapper.insert(rel);
    }

    /**
     * 初始化超级管理员账号
     */
    private void initSuperAdmin() {
        // 检查超级管理员是否已存在
       SysAuthIndexEntity existingAdmin = sysAuthIndexMapper.selectByAccount("admin");
        if (existingAdmin != null) {
            log.debug("超级管理员账号已存在，跳过初始化");
          return;
        }
        
        log.info("开始初始化超级管理员账号...");
        
        try {
            // 生成加密密码
            String encryptedPassword = PasswordEncoderUtil.encode("Admin@123456");
            
            // 创建认证索引
            String adminId = UuidUtil.generate();
           SysAuthIndexEntity admin = new SysAuthIndexEntity();
            admin.setId(adminId);
            admin.setUsername("admin");
            admin.setEmail("admin@sipanblog.com");
            admin.setHashPassword(encryptedPassword);
            admin.setUserType(UserTypeEnum.ADMIN);
            admin.setBizUserId(adminId);
            admin.setStatus(UserStatusEnum.NORMAL);
            // 超级管理员不需要首次修改密码
            admin.setIsFirstLogin(0);
            sysAuthIndexMapper.insert(admin);
            
            // 创建管理员详情
            UsrAdminEntity adminDetail = new UsrAdminEntity();
            adminDetail.setId(adminId);
            adminDetail.setAdminName("超级管理员");
            // 设置默认头像
            adminDetail.setAvatar("/default/avatar.png");
            adminDetail.setRoleCode("SUPER_ADMIN");
            adminDetail.setDataScope(DataScopeEnum.ALL);
            usrAdminMapper.insert(adminDetail);
            
            // 分配 ADMIN 角色
           SysRoleEntity adminRole = getRoleByCode("ADMIN");
            if (adminRole != null) {
               SysUserRoleRelEntity rel = new SysUserRoleRelEntity();
              rel.setId(UuidUtil.generate());
              rel.setUserId(adminId);
              rel.setRoleId(adminRole.getId());
                sysUserRoleRelMapper.insert(rel);
            }
            
            log.info("超级管理员账号初始化完成");
            log.info("用户名：admin");
            log.info("密码：Admin@123456");
            log.info("邮箱：admin@sipanblog.com");
        } catch (Exception e) {
            log.error("初始化超级管理员失败", e);
        }
    }

    /**
     * 根据编码获取角色
     */
    private SysRoleEntity getRoleByCode(String roleCode) {
        LambdaQueryWrapper<SysRoleEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRoleEntity::getRoleCode, roleCode);
        List<SysRoleEntity> roles = sysRoleMapper.selectList(queryWrapper);
        if (roles != null && !roles.isEmpty()) {
          return roles.get(0);
        }
      return null;
    }

    /**
     * 初始化博客标签
     */
    private void initBlogTags() {
        // 检查标签是否已存在
        List<BlogTagEntity> existingTags = blogTagMapper.selectList(null);
        if (existingTags != null && !existingTags.isEmpty()) {
            log.debug("博客标签已存在，跳过初始化");
          return;
        }
        
        log.info("开始初始化博客标签...");
        
        try {
           createTag("Java", "java", "Java 编程语言相关", 1);
           createTag("Spring Boot", "spring-boot", "Spring Boot 框架相关", 2);
           createTag("前端开发", "frontend", "前端技术相关", 3);
           createTag("Vue.js", "vuejs", "Vue.js 框架相关", 4);
           createTag("数据库", "database", "数据库技术相关", 5);
           createTag("MySQL", "mysql", "MySQL 数据库相关", 6);
           createTag("生活随笔", "life", "生活感悟和日常", 7);
           createTag("技术分享", "tech-share", "技术经验和心得", 8);
            
            log.info("博客标签初始化完成");
        } catch (Exception e) {
            log.error("初始化博客标签失败", e);
        }
    }

    /**
     * 创建标签
     */
    private BlogTagEntity createTag(String tagName, String tagCode, String description, int sortOrder) {
        BlogTagEntity tag = new BlogTagEntity();
        tag.setId(UuidUtil.generate());
        tag.setTagName(tagName);
        tag.setTagCode(tagCode);
        tag.setDescription(description);
        tag.setSortOrder(sortOrder);
        blogTagMapper.insert(tag);
        log.debug("创建标签：{}", tagName);
      return tag;
    }
}
