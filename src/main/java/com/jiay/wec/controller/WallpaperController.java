package com.jiay.wec.controller;

import com.jiay.wec.model.ApiResponse;
import com.jiay.wec.model.ScanResult;
import com.jiay.wec.service.SteamPathDetector;
import com.jiay.wec.service.WallpaperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class WallpaperController {

    @Autowired
    private WallpaperService wallpaperService;

    @Value("${app.default-config-dir:}")
    private String defaultConfigDir;

    @Value("${app.default-content-dir:}")
    private String defaultContentDir;

    /**
     * 首页
     */
    @GetMapping("/")
    public String index() {
        return "redirect:/index.html";
    }

    /**
     * 获取默认配置路径
     */
    @GetMapping("/api/defaults")
    @ResponseBody
    public ApiResponse<Map<String, String>> defaults() {
        Map<String, String> map = new HashMap<>();
        map.put("configDir", defaultConfigDir == null ? "" : defaultConfigDir);
        map.put("contentDir", defaultContentDir == null ? "" : defaultContentDir);
        return ApiResponse.ok(map);
    }

    /**
     * 自动检测 Steam 路径
     */
    @GetMapping("/api/auto-detect")
    @ResponseBody
    public ApiResponse<Map<String, Object>> autoDetect() {
        SteamPathDetector.DetectedPaths p = SteamPathDetector.detect();
        Map<String, Object> map = new HashMap<>();
        if (p == null) {
            map.put("found", false);
            return ApiResponse.ok(map);
        }
        map.put("found", true);
        map.put("steamDir", p.steamDir);
        map.put("configDir", p.configDir);
        map.put("contentDir", p.contentDir);
        map.put("configExists", p.configExists);
        map.put("contentExists", p.contentExists);
        return ApiResponse.ok(map);
    }

    /**
     * 扫描壁纸目录
     * POST /api/scan  body: { configDir, contentDir }
     */
    @PostMapping("/api/scan")
    @ResponseBody
    public ApiResponse<ScanResult> scan(@RequestBody Map<String, String> body) {
        String configDir = body.get("configDir");
        String contentDir = body.get("contentDir");
        if (configDir == null || configDir.isEmpty()) {
            return ApiResponse.error("请填写 wallpaper_engine/bin 目录路径");
        }
        if (contentDir == null || contentDir.isEmpty()) {
            return ApiResponse.error("请填写 workshop content 目录路径");
        }
        try {
            ScanResult result = wallpaperService.scan(configDir, contentDir);
            return ApiResponse.ok(result);
        } catch (Exception e) {
            return ApiResponse.error("扫描失败: " + e.getMessage());
        }
    }

    /**
     * 删除壁纸
     * POST /api/delete  body: { contentDir, ids: [...] }
     */
    @PostMapping("/api/delete")
    @ResponseBody
    public ApiResponse<List<String>> delete(@RequestBody Map<String, Object> body) {
        String contentDir = (String) body.get("contentDir");
        @SuppressWarnings("unchecked")
        List<String> ids = (List<String>) body.get("ids");

        if (contentDir == null || contentDir.isEmpty()) {
            return ApiResponse.error("contentDir 不能为空");
        }
        if (ids == null || ids.isEmpty()) {
            return ApiResponse.error("未选择任何要删除的壁纸");
        }
        try {
            List<String> success = wallpaperService.delete(contentDir, ids);
            return ApiResponse.ok(success);
        } catch (Exception e) {
            return ApiResponse.error("删除失败: " + e.getMessage());
        }
    }
}
