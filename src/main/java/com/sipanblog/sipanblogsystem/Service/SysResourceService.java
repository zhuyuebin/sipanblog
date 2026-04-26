package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.Entity.SysResourceEntity;
import com.sipanblog.sipanblogsystem.Enum.ResourceAuditStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysResourceMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统资源文件服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysResourceService {

    private final SysResourceMapper sysResourceMapper;

    /**
     * 保存文件资源信息
     */
    public void saveResource(SysResourceEntity resource) {
        sysResourceMapper.insert(resource);
        log.info("文件资源已保存：{}, URL: {}", resource.getId(), resource.getFileUrl());
    }

    /**
     * 根据用户 ID 和类型查询资源列表（只返回审核通过的资源）
     */
    public List<SysResourceEntity> listByUserIdAndType(String userId, Integer bizType) {
        LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysResourceEntity::getUserId, userId)
               .eq(SysResourceEntity::getBizType, bizType)
               .eq(SysResourceEntity::getDeleted, 0)
               // 只返回待审核和已通过的资源
               .in(SysResourceEntity::getAuditStatus, 
                   ResourceAuditStatusEnum.PENDING.getValue(),
                   ResourceAuditStatusEnum.APPROVED.getValue())
               .orderByDesc(SysResourceEntity::getCreateTime);
        return sysResourceMapper.selectList(wrapper);
    }

    /**
     * 根据 ID 获取资源
     */
    public SysResourceEntity getById(String id) {
        return sysResourceMapper.selectById(id);
    }

    /**
     * 删除资源（软删除）
     */
    public void deleteResource(String id) {
        SysResourceEntity resource = sysResourceMapper.selectById(id);
        if (resource != null) {
            resource.setDeleted(1);
            sysResourceMapper.updateById(resource);
            log.info("资源已软删除：{}", id);
        }
    }

    /**
     * 审核资源
     * @param resourceId 资源 ID
     * @param auditStatus 审核状态（2-通过，3-拒绝）
     * @param auditorId 审核人 ID
     * @param remark 审核备注（拒绝原因）
     */
    @Transactional(rollbackFor = Exception.class)
    public void auditResource(String resourceId, Integer auditStatus, String auditorId, String remark) {
        SysResourceEntity resource = sysResourceMapper.selectById(resourceId);
        if (resource == null) {
            throw new RuntimeException("资源不存在");
        }
        
        // 验证审核状态
        if (auditStatus != ResourceAuditStatusEnum.APPROVED.getValue() && 
            auditStatus != ResourceAuditStatusEnum.REJECTED.getValue()) {
            throw new RuntimeException("无效的审核状态");
        }
        
        // 更新审核信息
        resource.setAuditStatus(auditStatus);
        resource.setAuditTime(LocalDateTime.now());
        resource.setAuditorId(auditorId);
        resource.setAuditRemark(remark);
        
        sysResourceMapper.updateById(resource);
        log.info("资源审核完成：{}, 状态：{}, 审核人：{}", resourceId, auditStatus, auditorId);
    }

    /**
     * 根据审核状态查询资源列表
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param auditStatus 审核状态（可选）
     * @return 分页结果
     */
    public Page<SysResourceEntity> listByAuditStatus(Integer pageNum, Integer pageSize, Integer auditStatus) {
        Page<SysResourceEntity> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysResourceEntity> wrapper = new LambdaQueryWrapper<>();
        
        // 只查询图片类型的资源
        wrapper.like(SysResourceEntity::getFileType, "image");
        
        // 如果指定了审核状态，则按状态筛选
        if (auditStatus != null) {
            wrapper.eq(SysResourceEntity::getAuditStatus, auditStatus);
        }
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(SysResourceEntity::getCreateTime);
        
        return sysResourceMapper.selectPage(page, wrapper);
    }
}
