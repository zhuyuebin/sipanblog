package com.sipanblog.sipanblogsystem.Controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sipanblog.sipanblogsystem.DTO.OperLogQueryDTO;
import com.sipanblog.sipanblogsystem.DTO.ResponseDTO;
import com.sipanblog.sipanblogsystem.Entity.SysOperLogEntity;
import com.sipanblog.sipanblogsystem.Service.OperLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 操作日志控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/operlog")
@RequiredArgsConstructor
public class OperLogController {

    private static final String LOG_PREFIX = "[操作日志控制器]";
    
    private final OperLogService operLogService;

    /**
     * 分页查询操作日志列表
     * @param queryDTO 查询参数
     * @return 分页结果
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Page<SysOperLogEntity>> getOperLogList(OperLogQueryDTO queryDTO) {
        try {
            log.debug("{} 开始查询操作日志列表，参数：{}", LOG_PREFIX, queryDTO);
            Page<SysOperLogEntity> page = operLogService.listOperLogs(queryDTO);
            log.debug("{} 查询操作日志列表成功，总数：{}", LOG_PREFIX, page.getTotal());
          return ResponseDTO.success(page);
        } catch (Exception e) {
            log.error("{} 查询操作日志失败：error={}", LOG_PREFIX, e.getMessage(), e);
          return ResponseDTO.error("查询操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 获取操作日志详情
     * @param id 日志 ID
     * @return 日志详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<SysOperLogEntity> getOperLogDetail(@PathVariable String id) {
        try {
            log.debug("{} 开始查询操作日志详情，id={}", LOG_PREFIX, id);
           SysOperLogEntity operLog = operLogService.getById(id);
            if (operLog == null) {
                log.warn("{} 操作日志不存在，id={}", LOG_PREFIX, id);
              return ResponseDTO.error("操作日志不存在");
            }
            log.debug("{} 查询操作日志详情成功", LOG_PREFIX);
          return ResponseDTO.success(operLog);
        } catch (Exception e) {
            log.error("{} 查询操作日志详情失败：id={}, error={}", LOG_PREFIX, id, e.getMessage(), e);
          return ResponseDTO.error("查询操作日志详情失败：" + e.getMessage());
        }
    }

    /**
     * 删除操作日志（单条）
     * @param id 日志 ID
     * @return 删除结果
     */
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> deleteOperLog(@PathVariable String id) {
        try {
            boolean result = operLogService.removeById(id);
          return result ? ResponseDTO.success("删除成功", true) : ResponseDTO.error("删除失败");
        } catch (Exception e) {
          return ResponseDTO.error("删除操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 批量删除操作日志
     * @param ids 日志 ID 列表
     * @return 删除结果
     */
    @DeleteMapping("/batch-delete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> batchDeleteOperLog(@RequestBody java.util.List<String> ids) {
        try {
            if (ids == null || ids.isEmpty()) {
              return ResponseDTO.error("请选择要删除的记录");
            }
            
            boolean result = operLogService.removeByIds(ids);
          return result ? ResponseDTO.success("批量删除成功", true) : ResponseDTO.error("批量删除失败");
        } catch (Exception e) {
          return ResponseDTO.error("批量删除操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 清空所有操作日志
     * @return 清空结果
     */
    @DeleteMapping("/clear")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseDTO<Boolean> clearAllOperLog() {
        try {
            // 先查询所有日志 ID
            Page<SysOperLogEntity> page = new Page<>(1, 10000);
            LambdaQueryWrapper<SysOperLogEntity> wrapper = new LambdaQueryWrapper<>();
            Page<SysOperLogEntity> allLogs = operLogService.getBaseMapper().selectPage(page, wrapper);
            
            if (allLogs.getRecords() != null && !allLogs.getRecords().isEmpty()) {
                java.util.List<String> ids = allLogs.getRecords().stream()
                        .map(SysOperLogEntity::getId)
                        .collect(java.util.stream.Collectors.toList());
                operLogService.removeByIds(ids);
            }
            
          return ResponseDTO.success("清空成功", true);
        } catch (Exception e) {
          return ResponseDTO.error("清空操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 导出操作日志为 CSV 文件
     * @param queryDTO 查询参数
     * @return CSV 文件
     */
    @GetMapping("/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportOperLog(OperLogQueryDTO queryDTO) {
        try {
            // 查询所有符合条件的数据（不分页）
            queryDTO.setPageNum(1);
            queryDTO.setPageSize(10000);
            Page<SysOperLogEntity> page = operLogService.listOperLogs(queryDTO);
            List<SysOperLogEntity> records = page.getRecords();
            
            // 构建 CSV 内容
            StringBuilder csvContent = new StringBuilder();
            csvContent.append("ID，操作用户，用户类型，模块，业务类型，方法，URL,IP 地址，位置，参数，结果，状态，错误信息，耗时 (ms),操作时间\n");
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (SysOperLogEntity log : records) {
                csvContent.append(log.getId()).append(",");
                csvContent.append(log.getUsername() != null ? log.getUsername() : "").append(",");
                csvContent.append(log.getUserType() != null ? log.getUserType().getValue() : "").append(",");
                csvContent.append(log.getModule() != null ? log.getModule() : "").append(",");
                csvContent.append(log.getBusinessType() != null ? log.getBusinessType().getValue() : "").append(",");
                csvContent.append(log.getMethod() != null ? log.getMethod() : "").append(",");
                csvContent.append(log.getOperUrl() != null ? log.getOperUrl() : "").append(",");
                csvContent.append(log.getOperIp() != null ? log.getOperIp() : "").append(",");
                csvContent.append(log.getOperLocation() != null ? log.getOperLocation() : "").append(",");
                csvContent.append(log.getOperParam() != null ? log.getOperParam().replace("\n", " ").replace("\r", " ") : "").append(",");
                csvContent.append(log.getJsonResult() != null ? log.getJsonResult().replace("\n", " ").replace("\r", " ") : "").append(",");
                csvContent.append(log.getStatus() != null ? log.getStatus().getValue() : "").append(",");
                csvContent.append(log.getErrorMsg() != null ? log.getErrorMsg().replace("\n", " ").replace("\r", " ") : "").append(",");
                csvContent.append(log.getCostTime() != null ? log.getCostTime() : "").append(",");
                csvContent.append(log.getOperTime() != null ? log.getOperTime().format(formatter) : "").append("\n");
            }
            
            // 设置响应头
            HttpHeaders headers = new HttpHeaders();
            String fileName = "operation_logs_" + System.currentTimeMillis() + ".csv";
            headers.setContentDispositionFormData("attachment", new String(fileName.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1));
            headers.setContentType(MediaType.parseMediaType("text/csv;charset=UTF-8"));
            
            return new ResponseEntity<>(csvContent.toString().getBytes(StandardCharsets.UTF_8), headers, HttpStatus.OK);
        } catch (Exception e) {
            throw new RuntimeException("导出操作日志失败：" + e.getMessage());
        }
    }
}
