package com.sipanblog.sipanblogsystem.Controller;

import com.sipanblog.sipanblogsystem.DTO.ServerMonitorDTO;
import com.sipanblog.sipanblogsystem.Service.ServerMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务器监控 Controller
 */
@RestController
@RequestMapping("/api/admin/monitor")
@RequiredArgsConstructor
public class ServerMonitorController {
    
    private final ServerMonitorService serverMonitorService;
    
    /**
     * 获取服务器监控信息
     */
    @GetMapping("/server")
    public Map<String, Object> getServerInfo() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            ServerMonitorDTO serverInfo = serverMonitorService.getServerInfo();
            result.put("code", 200);
            result.put("msg", "获取成功");
            result.put("data", serverInfo);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "获取失败：" + e.getMessage());
        }
        
        return result;
    }
}
