package com.jiay.wec.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.jiay.wec.model.ScanResult;
import com.jiay.wec.model.Wallpaper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class WallpaperService {

    /**
     * 扫描目录，对比已订阅和未订阅的壁纸
     *
     * @param configDir  wallpaper_engine/bin 目录（含 workshopcache.json）
     * @param contentDir workshop/content/431960 目录
     */
    public ScanResult scan(String configDir, String contentDir) throws IOException {
        Path configPath = Paths.get(configDir).resolve("workshopcache.json");
        Path resDir = Paths.get(contentDir);

        // 1. 读取 workshopcache.json，获取已订阅 ID 集合
        JSONObject usedJson = readJsonFile(configPath);
        if (usedJson == null) {
            throw new IOException("无法读取配置文件: " + configPath);
        }

        JSONArray wallpapers = usedJson.getJSONArray("wallpapers");
        Set<String> subscribeSet = new HashSet<>();
        for (int i = 0; i < wallpapers.size(); i++) {
            JSONObject paper = wallpapers.getJSONObject(i);
            subscribeSet.add(paper.getString("workshopid"));
        }

        // 2. 遍历本地下载目录，构建壁纸列表
        List<Wallpaper> wallpaperList = new ArrayList<>();
        AtomicLong totalSize = new AtomicLong();
        AtomicLong subscribedSize = new AtomicLong();
        AtomicLong unsubscribedSize = new AtomicLong();
        AtomicLong subscribedCount = new AtomicLong();
        AtomicLong unsubscribedCount = new AtomicLong();

        File[] filesList = resDir.toFile().listFiles();
        if (filesList == null) {
            throw new IOException("无法读取下载目录: " + resDir);
        }

        for (File folder : filesList) {
            if (!folder.isDirectory()) {
                continue;
            }
            String paperId = folder.getName();
            long size = getFolderSize(folder);
            totalSize.addAndGet(size);

            Wallpaper wp = new Wallpaper();
            wp.setWorkshopId(paperId);
            wp.setPath(folder.getAbsolutePath());
            wp.setSize(size);

            // 读取 project.json 获取标题
            try {
                JSONObject detail = readJsonFile(resDir.resolve(paperId).resolve("project.json"));
                if (detail != null && detail.containsKey("title")) {
                    wp.setTitle(detail.getString("title"));
                } else {
                    wp.setTitle(paperId);
                }
            } catch (Exception e) {
                wp.setTitle(paperId);
            }

            boolean subscribed = subscribeSet.contains(paperId);
            wp.setSubscribed(subscribed);

            if (subscribed) {
                subscribedSize.addAndGet(size);
                subscribedCount.incrementAndGet();
            } else {
                unsubscribedSize.addAndGet(size);
                unsubscribedCount.incrementAndGet();
            }

            wallpaperList.add(wp);
        }

        // 按 size 倒序
        wallpaperList.sort((a, b) -> Long.compare(b.getSize(), a.getSize()));

        ScanResult result = new ScanResult();
        result.setTotalSize(totalSize.get());
        result.setSubscribedSize(subscribedSize.get());
        result.setUnsubscribedSize(unsubscribedSize.get());
        result.setSubscribedCount((int) subscribedCount.get());
        result.setUnsubscribedCount((int) unsubscribedCount.get());
        result.setWallpapers(wallpaperList);
        result.setConfigPath(configPath.toString());
        result.setContentPath(resDir.toString());
        return result;
    }

    /**
     * 批量删除壁纸目录
     *
     * @param contentDir 壁纸内容根目录
     * @param paperIds   要删除的壁纸 ID 列表
     * @return 成功删除的 ID
     */
    public List<String> delete(String contentDir, List<String> paperIds) {
        List<String> success = new ArrayList<>();
        Path resDir = Paths.get(contentDir).toAbsolutePath().normalize();

        for (String paperId : paperIds) {
            // 防御：paperId 必须是纯目录名（Workshop ID 是数字字符串），禁止路径穿越
            if (!isSafePaperId(paperId)) {
                System.err.println("拒绝删除：非法 paperId = " + paperId);
                continue;
            }
            Path target = resDir.resolve(paperId).normalize();
            // 再次确认目标仍在 resDir 下
            if (!target.startsWith(resDir)) {
                System.err.println("拒绝删除：路径逃逸, paperId = " + paperId);
                continue;
            }
            try {
                if (Files.exists(target)) {
                    deleteFolderRecursive(target);
                    success.add(paperId);
                }
            } catch (IOException e) {
                // 单个失败不影响其他
                System.err.println("删除失败 " + paperId + ": " + e.getMessage());
            }
        }
        return success;
    }

    /**
     * 校验 paperId 安全性：
     * 1) 非空
     * 2) 不包含路径分隔符 / \ 和 ..
     * 3) 只允许数字和字母（Steam Workshop ID 是纯数字，但标题可能带字母，这里保守放宽）
     */
    private boolean isSafePaperId(String paperId) {
        if (paperId == null || paperId.isEmpty()) return false;
        // 禁止任何路径相关字符
        if (paperId.contains("..") || paperId.contains("/") || paperId.contains("\\")
                || paperId.contains(":") || paperId.contains("*") || paperId.contains("?")
                || paperId.contains("\"") || paperId.contains("<") || paperId.contains(">")
                || paperId.contains("|")) {
            return false;
        }
        // Workshop ID 通常是纯数字，但为了兼容，允许字母、数字、下划线、短横线和点
        return paperId.matches("^[A-Za-z0-9._-]+$");
    }

    // =============== 辅助方法 ===============

    private JSONObject readJsonFile(Path path) {
        try (Stream<String> lines = Files.lines(path, StandardCharsets.UTF_8)) {
            String content = lines.collect(Collectors.joining());
            return JSONObject.parseObject(content);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 递归计算文件夹大小
     */
    private long getFolderSize(File folder) {
        long length = 0;
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile()) {
                    length += f.length();
                } else if (f.isDirectory()) {
                    length += getFolderSize(f);
                }
            }
        }
        return length;
    }

    /**
     * 递归删除目录
     */
    private void deleteFolderRecursive(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        if (Files.isDirectory(folder)) {
            try (Stream<Path> children = Files.list(folder)) {
                children.forEach(child -> {
                    try {
                        deleteFolderRecursive(child);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            } catch (RuntimeException e) {
                if (e.getCause() instanceof IOException) {
                    throw (IOException) e.getCause();
                }
                throw e;
            }
        }
        Files.deleteIfExists(folder);
    }
}
