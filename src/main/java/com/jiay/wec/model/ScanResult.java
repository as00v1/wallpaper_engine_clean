package com.jiay.wec.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 扫描结果汇总
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScanResult {
    /**
     * 总占用字节
     */
    private long totalSize;

    /**
     * 已订阅占用字节
     */
    private long subscribedSize;

    /**
     * 已取消订阅占用字节
     */
    private long unsubscribedSize;

    /**
     * 已订阅数量
     */
    private int subscribedCount;

    /**
     * 已取消订阅数量（可清理的）
     */
    private int unsubscribedCount;

    /**
     * 壁纸列表
     */
    private List<Wallpaper> wallpapers;

    /**
     * 原始配置文件路径
     */
    private String configPath;

    /**
     * 原始内容目录路径
     */
    private String contentPath;

    public String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else if (bytes < 1024L * 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
        }
    }

    public String getTotalSizeDisplay() {
        return formatSize(totalSize);
    }

    public String getSubscribedSizeDisplay() {
        return formatSize(subscribedSize);
    }

    public String getUnsubscribedSizeDisplay() {
        return formatSize(unsubscribedSize);
    }
}
