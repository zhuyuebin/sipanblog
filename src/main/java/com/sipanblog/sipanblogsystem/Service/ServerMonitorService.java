package com.sipanblog.sipanblogsystem.Service;

import com.sipanblog.sipanblogsystem.DTO.ServerMonitorDTO;

/**
 * 服务器监控 Service
 */
public interface ServerMonitorService {
    
    /**
     * 获取服务器监控信息
     * @return 服务器监控信息
     */
    ServerMonitorDTO getServerInfo();
}
