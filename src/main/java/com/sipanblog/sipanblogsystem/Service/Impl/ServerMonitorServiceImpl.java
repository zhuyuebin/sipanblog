package com.sipanblog.sipanblogsystem.Service.Impl;

import com.sipanblog.sipanblogsystem.DTO.ServerMonitorDTO;
import com.sipanblog.sipanblogsystem.Service.ServerMonitorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 服务器监控 Service 实现类
 */
@Slf4j
@Service
public class ServerMonitorServiceImpl implements ServerMonitorService {
    
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @Override
    public ServerMonitorDTO getServerInfo() {
        ServerMonitorDTO monitorDTO = new ServerMonitorDTO();
        
        // 设置 CPU 信息
        monitorDTO.setCpu(getCpuInfo());
        
        // 设置内存信息
        monitorDTO.setMemory(getMemoryInfo());
        
        // 设置 JVM 信息
        monitorDTO.setJvm(getJvmInfo());
        
        // 设置磁盘信息
        monitorDTO.setDisks(getDiskInfo());
        
        // 设置系统信息
        monitorDTO.setSystem(getSystemInfo());
        
        return monitorDTO;
    }
    
    /**
     * 获取 CPU 信息
     */
    private ServerMonitorDTO.CpuInfo getCpuInfo() {
        ServerMonitorDTO.CpuInfo cpuInfo = new ServerMonitorDTO.CpuInfo();
        
        try {
            // 获取 CPU 核心数
            int cpuNum = Runtime.getRuntime().availableProcessors();
            cpuInfo.setCpuNum(cpuNum);
            
            // 获取 CPU 使用率（通过 OperatingSystemMXBean）
            com.sun.management.OperatingSystemMXBean osBean = 
                (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            
            double cpuLoad = osBean.getCpuLoad();
            if (cpuLoad < 0) {
                cpuLoad = 0;
            }
            
            double used = cpuLoad * 100;
            double free = 100 - used;
            
            cpuInfo.setUsed(Math.round(used * 100.0) / 100.0);
            cpuInfo.setFree(Math.round(free * 100.0) / 100.0);
        } catch (Exception e) {
            log.error("获取CPU信息失败", e);
            cpuInfo.setCpuNum(Runtime.getRuntime().availableProcessors());
            cpuInfo.setUsed(0);
            cpuInfo.setFree(100);
        }
        
        return cpuInfo;
    }
    
    /**
     * 获取内存信息
     */
    private ServerMonitorDTO.MemoryInfo getMemoryInfo() {
        ServerMonitorDTO.MemoryInfo memoryInfo = new ServerMonitorDTO.MemoryInfo();
        
        try {
            // 判断是否为 Linux 系统
            String osName = System.getProperty("os.name").toLowerCase();
            
            if (osName.contains("linux")) {
                // Linux 系统：读取 /proc/meminfo 获取准确的内存信息
                return getLinuxMemoryInfo();
            } else {
                // Windows/Mac 系统：使用 Java API
                return getJavaMemoryInfo();
            }
        } catch (Exception e) {
            log.error("获取内存信息失败", e);
            memoryInfo.setTotal(0);
            memoryInfo.setUsed(0);
            memoryInfo.setFree(0);
            memoryInfo.setUsage(0);
        }
        
        return memoryInfo;
    }
    
    /**
     * 获取 Linux 系统内存信息（排除 buffers/cache）
     */
    private ServerMonitorDTO.MemoryInfo getLinuxMemoryInfo() {
        ServerMonitorDTO.MemoryInfo memoryInfo = new ServerMonitorDTO.MemoryInfo();
        
        try {
            Process process = Runtime.getRuntime().exec("cat /proc/meminfo");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            
            long totalMem = 0;
            long availableMem = 0;
            String line;
            
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MemTotal:")) {
                    // 提取数值（单位是 KB）
                    totalMem = Long.parseLong(line.replaceAll("[^0-9]", "").trim()) * 1024;
                } else if (line.startsWith("MemAvailable:")) {
                    // MemAvailable 是真正可用的内存（排除 buffers/cache）
                    availableMem = Long.parseLong(line.replaceAll("[^0-9]", "").trim()) * 1024;
                }
            }
            
            reader.close();
            process.waitFor();
            
            long usedMem = totalMem - availableMem;
            
            double totalMB = totalMem / 1024.0 / 1024.0;
            double usedMB = usedMem / 1024.0 / 1024.0;
            double freeMB = availableMem / 1024.0 / 1024.0;
            double usage = (usedMem * 100.0) / totalMem;
            
            memoryInfo.setTotal(Math.round(totalMB * 100.0) / 100.0);
            memoryInfo.setUsed(Math.round(usedMB * 100.0) / 100.0);
            memoryInfo.setFree(Math.round(freeMB * 100.0) / 100.0);
            memoryInfo.setUsage(Math.round(usage * 100.0) / 100.0);
        } catch (Exception e) {
            log.error("获取 Linux 内存信息失败，回退到 Java API", e);
            return getJavaMemoryInfo();
        }
        
        return memoryInfo;
    }
    
    /**
     * 使用 Java API 获取内存信息（适用于 Windows/Mac）
     */
    private ServerMonitorDTO.MemoryInfo getJavaMemoryInfo() {
        ServerMonitorDTO.MemoryInfo memoryInfo = new ServerMonitorDTO.MemoryInfo();
        
        try {
            com.sun.management.OperatingSystemMXBean osBean = 
                (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            
            long totalMem = osBean.getTotalPhysicalMemorySize();
            long freeMem = osBean.getFreePhysicalMemorySize();
            long usedMem = totalMem - freeMem;
            
            double totalMB = totalMem / 1024.0 / 1024.0;
            double usedMB = usedMem / 1024.0 / 1024.0;
            double freeMB = freeMem / 1024.0 / 1024.0;
            double usage = (usedMem * 100.0) / totalMem;
            
            memoryInfo.setTotal(Math.round(totalMB * 100.0) / 100.0);
            memoryInfo.setUsed(Math.round(usedMB * 100.0) / 100.0);
            memoryInfo.setFree(Math.round(freeMB * 100.0) / 100.0);
            memoryInfo.setUsage(Math.round(usage * 100.0) / 100.0);
        } catch (Exception e) {
            log.error("获取 Java 内存信息失败", e);
            memoryInfo.setTotal(0);
            memoryInfo.setUsed(0);
            memoryInfo.setFree(0);
            memoryInfo.setUsage(0);
        }
        
        return memoryInfo;
    }
    
    /**
     * 获取 JVM 信息
     */
    private ServerMonitorDTO.JvmInfo getJvmInfo() {
        ServerMonitorDTO.JvmInfo jvmInfo = new ServerMonitorDTO.JvmInfo();
        
        try {
            long totalMem = Runtime.getRuntime().totalMemory();
            long freeMem = Runtime.getRuntime().freeMemory();
            long usedMem = totalMem - freeMem;
            
            double totalMB = totalMem / 1024.0 / 1024.0;
            double usedMB = usedMem / 1024.0 / 1024.0;
            double freeMB = freeMem / 1024.0 / 1024.0;
            double usage = (usedMem * 100.0) / totalMem;
            
            jvmInfo.setTotal(Math.round(totalMB * 100.0) / 100.0);
            jvmInfo.setUsed(Math.round(usedMB * 100.0) / 100.0);
            jvmInfo.setFree(Math.round(freeMB * 100.0) / 100.0);
            jvmInfo.setUsage(Math.round(usage * 100.0) / 100.0);
            
            // JDK 信息
            Properties props = System.getProperties();
            jvmInfo.setVersion(props.getProperty("java.version"));
            jvmInfo.setName(props.getProperty("java.vm.name"));
            
            // 启动时间
            long startTime = ManagementFactory.getRuntimeMXBean().getStartTime();
            jvmInfo.setStartTime(LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(startTime), 
                java.time.ZoneId.systemDefault()
            ).format(DATE_TIME_FORMATTER));
            
            // 运行时长（小时）
            long uptime = ManagementFactory.getRuntimeMXBean().getUptime();
            jvmInfo.setRunTime(Math.round((uptime / 1000.0 / 3600.0) * 100.0) / 100.0);
        } catch (Exception e) {
            log.error("获取JVM信息失败", e);
            jvmInfo.setTotal(0);
            jvmInfo.setUsed(0);
            jvmInfo.setFree(0);
            jvmInfo.setUsage(0);
            jvmInfo.setVersion("未知");
            jvmInfo.setName("未知");
            jvmInfo.setStartTime("未知");
            jvmInfo.setRunTime(0);
        }
        
        return jvmInfo;
    }
    
    /**
     * 获取磁盘信息
     */
    private List<ServerMonitorDTO.DiskInfo> getDiskInfo() {
        List<ServerMonitorDTO.DiskInfo> diskList = new ArrayList<>();
        
        try {
            // 获取所有文件系统根目录
            File[] roots = File.listRoots();
            
            for (File root : roots) {
                ServerMonitorDTO.DiskInfo diskInfo = new ServerMonitorDTO.DiskInfo();
                
                long totalSpace = root.getTotalSpace();
                long freeSpace = root.getFreeSpace();
                long usedSpace = totalSpace - freeSpace;
                
                if (totalSpace > 0) {
                    double totalGB = totalSpace / 1024.0 / 1024.0 / 1024.0;
                    double freeGB = freeSpace / 1024.0 / 1024.0 / 1024.0;
                    double usedGB = usedSpace / 1024.0 / 1024.0 / 1024.0;
                    double usage = (usedSpace * 100.0) / totalSpace;
                    
                    diskInfo.setDirName(root.getPath());
                    diskInfo.setSysTypeName(System.getProperty("os.name"));
                    diskInfo.setTotal(Math.round(totalGB * 100.0) / 100.0);
                    diskInfo.setFree(Math.round(freeGB * 100.0) / 100.0);
                    diskInfo.setUsed(Math.round(usedGB * 100.0) / 100.0);
                    diskInfo.setUsage(Math.round(usage * 100.0) / 100.0);
                    
                    diskList.add(diskInfo);
                }
            }
        } catch (Exception e) {
            log.error("获取磁盘信息失败", e);
        }
        
        return diskList;
    }
    
    /**
     * 获取系统信息
     */
    private ServerMonitorDTO.SystemInfo getSystemInfo() {
        ServerMonitorDTO.SystemInfo systemInfo = new ServerMonitorDTO.SystemInfo();
        
        try {
            InetAddress address = InetAddress.getLocalHost();
            systemInfo.setComputerName(address.getHostName());
            systemInfo.setComputerIp(address.getHostAddress());
            
            Properties props = System.getProperties();
            String osName = props.getProperty("os.name");
            systemInfo.setOsName(osName);
            systemInfo.setOsArch(props.getProperty("os.arch"));
            systemInfo.setOsVersion(props.getProperty("os.version"));
            systemInfo.setUserName(props.getProperty("user.name"));
            systemInfo.setUserDir(props.getProperty("user.dir"));
            
            // 如果是 Linux 系统，尝试获取发行版信息
            if (osName.toLowerCase().contains("linux")) {
                systemInfo.setOsDistribution(getLinuxDistribution());
            } else {
                systemInfo.setOsDistribution(osName);
            }
        } catch (Exception e) {
            log.error("获取系统信息失败", e);
            systemInfo.setComputerName("未知");
            systemInfo.setComputerIp("未知");
            systemInfo.setOsName("未知");
            systemInfo.setOsArch("未知");
            systemInfo.setOsVersion("未知");
            systemInfo.setOsDistribution("未知");
            systemInfo.setUserName("未知");
            systemInfo.setUserDir("未知");
        }
        
        return systemInfo;
    }
    
    /**
     * 获取 Linux 发行版信息
     */
    private String getLinuxDistribution() {
        try {
            // 方法 1: 尝试读取 /etc/os-release（大多数现代 Linux 发行版）
            File osRelease = new File("/etc/os-release");
            if (osRelease.exists()) {
                BufferedReader reader = new BufferedReader(new java.io.FileReader(osRelease));
                String line;
                String name = "";
                String version = "";
                
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("PRETTY_NAME=")) {
                        // PRETTY_NAME="Ubuntu 22.04.3 LTS"
                        String value = line.substring(line.indexOf('=') + 1).trim();
                        // 移除引号
                        if (value.startsWith("\"") && value.endsWith("\"")) {
                            value = value.substring(1, value.length() - 1);
                        }
                        reader.close();
                        return value;
                    }
                    if (line.startsWith("NAME=") && name.isEmpty()) {
                        name = line.substring(line.indexOf('=') + 1).trim();
                        if (name.startsWith("\"") && name.endsWith("\"")) {
                            name = name.substring(1, name.length() - 1);
                        }
                    }
                    if (line.startsWith("VERSION=") && version.isEmpty()) {
                        version = line.substring(line.indexOf('=') + 1).trim();
                        if (version.startsWith("\"") && version.endsWith("\"")) {
                            version = version.substring(1, version.length() - 1);
                        }
                    }
                }
                reader.close();
                
                if (!name.isEmpty()) {
                    return version.isEmpty() ? name : name + " " + version;
                }
            }
            
            // 方法 2: 尝试使用 lsb_release 命令
            Process process = Runtime.getRuntime().exec("lsb_release -ds");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String result = reader.readLine();
            reader.close();
            process.waitFor();
            
            if (result != null && !result.isEmpty()) {
                // 移除引号
                if (result.startsWith("\"") && result.endsWith("\"")) {
                    result = result.substring(1, result.length() - 1);
                }
                return result;
            }
            
            // 方法 3: 尝试读取其他发行版特定文件
            String[] releaseFiles = {
                "/etc/redhat-release",    // CentOS/RHEL
                "/etc/debian_version",    // Debian
                "/etc/arch-release"      // Arch Linux
            };
            
            for (String filePath : releaseFiles) {
                File file = new File(filePath);
                if (file.exists()) {
                    BufferedReader br = new BufferedReader(new java.io.FileReader(file));
                    String content = br.readLine();
                    br.close();
                    if (content != null && !content.isEmpty()) {
                        return content.trim();
                    }
                }
            }
            
            return "Linux";
        } catch (Exception e) {
            log.error("获取 Linux 发行版信息失败", e);
            return "Linux";
        }
    }
}
