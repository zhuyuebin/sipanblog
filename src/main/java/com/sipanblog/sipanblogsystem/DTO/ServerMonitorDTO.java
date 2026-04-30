package com.sipanblog.sipanblogsystem.DTO;

import lombok.Data;

/**
 * 服务器监控信息 DTO
 */
@Data
public class ServerMonitorDTO {
    
    /**
     * CPU 信息
     */
    private CpuInfo cpu;
    
    /**
     * 内存信息
     */
    private MemoryInfo memory;
    
    /**
     * JVM 信息
     */
    private JvmInfo jvm;
    
    /**
     * 磁盘信息列表
     */
    private java.util.List<DiskInfo> disks;
    
    /**
     * 系统信息
     */
    private SystemInfo system;
    
    /**
     * CPU 信息内部类
     */
    @Data
    public static class CpuInfo {
        /**
         * CPU 核心数
         */
        private int cpuNum;
        
        /**
         * CPU 使用率
         */
        private double used;
        
        /**
         * CPU 空闲率
         */
        private double free;
    }
    
    /**
     * 内存信息内部类
     */
    @Data
    public static class MemoryInfo {
        /**
         * 总内存（MB）
         */
        private double total;
        
        /**
         * 已用内存（MB）
         */
        private double used;
        
        /**
         * 空闲内存（MB）
         */
        private double free;
        
        /**
         * 内存使用率
         */
        private double usage;
    }
    
    /**
     * JVM 信息内部类
     */
    @Data
    public static class JvmInfo {
        /**
         * JVM 总内存（MB）
         */
        private double total;
        
        /**
         * JVM 已用内存（MB）
         */
        private double used;
        
        /**
         * JVM 空闲内存（MB）
         */
        private double free;
        
        /**
         * JVM 内存使用率
         */
        private double usage;
        
        /**
         * JDK 版本
         */
        private String version;
        
        /**
         * JVM 名称
         */
        private String name;
        
        /**
         * 启动时间
         */
        private String startTime;
        
        /**
         * 运行时长（小时）
         */
        private double runTime;
    }
    
    /**
     * 磁盘信息内部类
     */
    @Data
    public static class DiskInfo {
        /**
         * 盘符路径
         */
        private String dirName;
        
        /**
         * 文件系统类型
         */
        private String sysTypeName;
        
        /**
         * 总空间（GB）
         */
        private double total;
        
        /**
         * 剩余空间（GB）
         */
        private double free;
        
        /**
         * 已用空间（GB）
         */
        private double used;
        
        /**
         * 磁盘使用率
         */
        private double usage;
    }
    
    /**
     * 系统信息内部类
     */
    @Data
    public static class SystemInfo {
        /**
         * 服务器名称
         */
        private String computerName;
        
        /**
         * 服务器 IP
         */
        private String computerIp;
        
        /**
         * 操作系统名称
         */
        private String osName;
        
        /**
         * 系统架构
         */
        private String osArch;
        
        /**
         * 系统版本
         */
        private String osVersion;
        
        /**
         * Linux 发行版名称（如 Ubuntu 22.04、CentOS 7 等）
         */
        private String osDistribution;
        
        /**
         * 用户名称
         */
        private String userName;
        
        /**
         * 项目路径
         */
        private String userDir;
    }
}
