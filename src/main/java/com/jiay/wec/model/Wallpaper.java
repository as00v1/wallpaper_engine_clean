package com.jiay.wec.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 壁纸信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Wallpaper {
    /**
     * Steam 创意工坊 ID
     */
    private String workshopId;

    /**
     * 壁纸标题
     */
    private String title;

    /**
     * 本地文件夹路径
     */
    private String path;

    /**
     * 文件夹大小（字节）
     */
    private long size;

    /**
     * 是否已订阅（true=已订阅，false=已取消订阅）
     */
    private boolean subscribed;

    /**
     * 大小的人类可读格式
     */
    public String getSizeDisplay() {
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.2f KB", size / 1024.0);
        } else if (size < 1024L * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", size / (1024.0 * 1024 * 1024));
        }
    }
}
