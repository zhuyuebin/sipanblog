package com.sipanblog.sipanblogsystem.Service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sipanblog.sipanblogsystem.DTO.OperLogQueryDTO;
import com.sipanblog.sipanblogsystem.Entity.SysOperLogEntity;
import com.sipanblog.sipanblogsystem.Enum.BusinessTypeEnum;
import com.sipanblog.sipanblogsystem.Enum.OperStatusEnum;
import com.sipanblog.sipanblogsystem.Mapper.SysOperLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * 操作日志服务类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperLogService extends ServiceImpl<SysOperLogMapper, SysOperLogEntity> {

    private static final String LOG_PREFIX = "[操作日志服务]";
    
    private final SysOperLogMapper sysOperLogMapper;

    /**
     * 分页查询操作日志
     * @param queryDTO 查询参数
     * @return 分页结果
     */
    public Page<SysOperLogEntity> listOperLogs(OperLogQueryDTO queryDTO) {
        log.debug("{} 开始查询操作日志，参数：pageNum={}, pageSize={}, module={}, businessType={}, status={}",
                LOG_PREFIX, queryDTO.getPageNum(), queryDTO.getPageSize(), 
                queryDTO.getModule(), queryDTO.getBusinessType(), queryDTO.getStatus());
        
        Page<SysOperLogEntity> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        QueryWrapper<SysOperLogEntity> wrapper = buildQueryWrapper(queryDTO);
        
        // 【性能优化】列表查询时不返回大字段（oper_param、json_result、error_msg）
        wrapper.select(
            "id", "user_id", "user_type", "username",
            "module", "business_type", "method", "request_method", "oper_name",
            "oper_url", "oper_ip", "oper_location", "user_agent",
            "status", "cost_time", "oper_time", "create_time"
        );
        
        Page<SysOperLogEntity> result = sysOperLogMapper.selectPage(page, wrapper);
        
        log.debug("{} 查询操作日志完成，总数：{}, 当前页数量：{}", 
                LOG_PREFIX, result.getTotal(), result.getRecords().size());
        
        return result;
    }

    /**
     * 构建查询条件
     * @param queryDTO 查询参数
     * @return 查询条件
     */
  private QueryWrapper<SysOperLogEntity> buildQueryWrapper(OperLogQueryDTO queryDTO) {
     QueryWrapper<SysOperLogEntity> wrapper = new QueryWrapper<>();
     
     // 按用户 ID 查询
     if (StringUtils.hasText(queryDTO.getUserId())) {
       wrapper.eq("user_id", queryDTO.getUserId());
     }
     
     // 按用户名关键词模糊查询
     if (StringUtils.hasText(queryDTO.getUsernameKeyword())) {
       wrapper.like("username", queryDTO.getUsernameKeyword());
     }
     
     // 按功能模块查询
     if (StringUtils.hasText(queryDTO.getModule())) {
       wrapper.eq("module", queryDTO.getModule());
     }
     
     // 按业务类型查询
     if (queryDTO.getBusinessType() != null) {
       wrapper.eq("business_type", queryDTO.getBusinessType());
     }
     
     // 按操作状态查询
     if (queryDTO.getStatus() != null) {
       wrapper.eq("status", queryDTO.getStatus());
     }
     
     // 按时间范围查询
     if (StringUtils.hasText(queryDTO.getStartTime())) {
       LocalDateTime startDateTime = parseDate(queryDTO.getStartTime()).atStartOfDay();
       wrapper.ge("oper_time", startDateTime);
     }
     
     if (StringUtils.hasText(queryDTO.getEndTime())) {
       LocalDateTime endDateTime = parseDate(queryDTO.getEndTime()).atTime(LocalTime.MAX);
       wrapper.le("oper_time", endDateTime);
     }
     
     // 排序
     String orderBy = queryDTO.getOrderBy();
     if (!StringUtils.hasText(orderBy)) {
       orderBy = "oper_time";
     }
     
     if ("asc".equalsIgnoreCase(queryDTO.getOrder())) {
       wrapper.orderByAsc(true, chooseColumn(orderBy));
     } else {
       wrapper.orderByDesc(true, chooseColumn(orderBy));
     }
     
   return wrapper;
   }

   /**
    * 获取排序字段
    * @param orderBy 排序字段
    * @return 对应的字段名
    */
  private String chooseColumn(String orderBy) {
     switch (orderBy) {
       case "user_id":
       return "user_id";
       case "username":
       return "username";
       case "module":
       return "module";
       case "business_type":
       return "business_type";
       case "status":
       return "status";
       case "oper_time":
       default:
       return "oper_time";
     }
   }

    /**
     * 解析日期字符串
     * @param dateStr 日期字符串（格式：yyyy-MM-dd）
     * @return LocalDate
     */
    private LocalDate parseDate(String dateStr) {
        try {
           return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception e) {
            log.warn("日期格式解析失败：{}", dateStr, e);
           return LocalDate.now();
        }
    }

    /**
     * 根据 value 获取 BusinessTypeEnum
     */
    private BusinessTypeEnum getBusinessTypeEnum(Integer value) {
        if (value == null) {
           return null;
        }
        for (BusinessTypeEnum type : BusinessTypeEnum.values()) {
            if (type.getValue().equals(value)) {
               return type;
            }
        }
       return null;
    }

    /**
     * 根据 value 获取 OperStatusEnum
     */
    private OperStatusEnum getOperStatusEnum(Integer value) {
        if (value == null) {
           return null;
        }
        for (OperStatusEnum status : OperStatusEnum.values()) {
            if (status.getValue().equals(value)) {
               return status;
            }
        }
       return null;
    }

    /**
     * 保存操作日志
     * @param operLog 操作日志实体
     */
    public void saveOperLog(SysOperLogEntity operLog) {
        try {
            log.info("{} 开始保存操作日志：userId={}, username={}, module={}, businessType={}, method={}",
                    LOG_PREFIX, operLog.getUserId(), 
                    operLog.getUsername() != null ? operLog.getUsername().substring(0, Math.min(20, operLog.getUsername().length())) : "null",
                    operLog.getModule(), operLog.getBusinessType(), operLog.getMethod());
            
            sysOperLogMapper.insert(operLog);
            
            log.info("{} 保存操作日志成功：id={}", LOG_PREFIX, operLog.getId());
        } catch (Exception e) {
            log.error("{} 保存操作日志失败：userId={}, username={}, module={}, error={}",
                    LOG_PREFIX, operLog.getUserId(), 
                    operLog.getUsername() != null ? operLog.getUsername().substring(0, Math.min(20, operLog.getUsername().length())) : "null",
                    operLog.getModule(), e.getMessage(), e);
            throw new RuntimeException("保存操作日志失败：" + e.getMessage(), e);
        }
    }
}
