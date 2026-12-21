package com.jiay.wec.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 自动检测 Steam 安装路径
 */
public class SteamPathDetector {

    /** Steam Workshop 内容目录（431960 是 Wallpaper Engine 的 AppID） */
    public static final String CONTENT_APP_ID = "431960";

    /**
     * 检测 Steam 安装路径
     * 返回 { configDir, contentDir, steamDir } 或 null 表示未找到
     */
    public static DetectedPaths detect() {
        // 1. 先查注册表
        String steamDir = queryRegistry();

        // 2. 再查常见默认路径
        if (steamDir == null || steamDir.isEmpty()) {
            steamDir = guessDefaultPaths();
        }

        if (steamDir == null || steamDir.isEmpty()) {
            return null;
        }

        Path binDir = Paths.get(steamDir, "steamapps", "common", "wallpaper_engine", "bin");
        Path contentDir = Paths.get(steamDir, "steamapps", "workshop", "content", CONTENT_APP_ID);

        DetectedPaths result = new DetectedPaths();
        result.steamDir = steamDir;
        result.configDir = binDir.toString();
        result.contentDir = contentDir.toString();
        result.configExists = Files.exists(binDir.resolve("workshopcache.json"));
        result.contentExists = Files.isDirectory(contentDir);

        return result;
    }

    /**
     * 查询 Windows 注册表找 Steam 安装路径
     * 先查 HKCU\Software\Valve\Steam，再查 HKLM
     */
    private static String queryRegistry() {
        String[] regPaths = {
                "HKCU\\Software\\Valve\\Steam",
                "HKLM\\Software\\Valve\\Steam",
                "HKLM\\Software\\WOW6432Node\\Valve\\Steam"
        };
        String[] valueNames = {"SteamPath", "InstallPath"};

        for (String regPath : regPaths) {
            for (String valueName : valueNames) {
                String val = readRegistry(regPath, valueName);
                if (val != null && !val.trim().isEmpty()) {
                    Path p = Paths.get(val.trim());
                    if (Files.isDirectory(p)) {
                        return p.toAbsolutePath().toString();
                    }
                }
            }
        }
        return null;
    }

    /**
     * 用 cmd /c query 读取注册表值
     */
    private static String readRegistry(String regPath, String valueName) {
        try {
            // 避免因 Windows 注册表重定向导致 32/64 位问题，同时查 32 位视图
            String[] commands = {
                    "cmd", "/c", "reg", "query", regPath, "/v", valueName, "/reg:32",
                    "cmd", "/c", "reg", "query", regPath, "/v", valueName
            };
            for (int i = 0; i < commands.length; i += 5) {
                String[] cmd = new String[]{commands[i], commands[i + 1], commands[i + 2], commands[i + 3], commands[i + 4]};
                Process p = Runtime.getRuntime().exec(cmd);
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), "GBK"))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        // 输出类似: "    SteamPath    REG_SZ    E:\Program Files (x86)\Steam"
                        if (line.startsWith(valueName)) {
                            // 去掉前面的 valueName + REG_xxx 类型
                            int idx = line.indexOf("REG_SZ");
                            if (idx >= 0) {
                                String after = line.substring(idx + "REG_SZ".length()).trim();
                                if (!after.isEmpty()) {
                                    return after;
                                }
                            }
                            int idx2 = line.indexOf("REG_EXPAND_SZ");
                            if (idx2 >= 0) {
                                String after = line.substring(idx2 + "REG_EXPAND_SZ".length()).trim();
                                if (!after.isEmpty()) {
                                    return after;
                                }
                            }
                        }
                    }
                }
                p.waitFor();
            }
        } catch (Exception ignored) {
            // 读注册表失败就忽略
        }
        return null;
    }

    /**
     * 猜测常见默认安装路径
     */
    private static String guessDefaultPaths() {
        // 收集所有可能的盘符
        List<String> drives = new ArrayList<>();
        File[] roots = File.listRoots();
        if (roots != null) {
            for (File r : roots) {
                String rootPath = r.getAbsolutePath(); // 如 "C:\"
                String driveLetter = rootPath.substring(0, 1);
                drives.add(driveLetter);
            }
        }
        // 常用默认路径模板
        String[] templates = {
                "%s:\\Program Files (x86)\\Steam",
                "%s:\\Program Files\\Steam",
                "%s:\\Steam",
                "%s:\\Games\\Steam",
                "%s:\\Program Files (x86)\\Valve\\Steam"
        };

        for (String drive : drives) {
            for (String tpl : templates) {
                String candidate = String.format(tpl, drive);
                File dir = new File(candidate);
                if (dir.isDirectory()) {
                    // 进一步验证是否真的是 Steam 目录
                    File steamExe = new File(candidate, "Steam.exe");
                    if (steamExe.exists() || new File(candidate, "steamapps").isDirectory()) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    /**
     * 自动检测结果
     */
    public static class DetectedPaths {
        public String steamDir;
        public String configDir;
        public String contentDir;
        public boolean configExists;
        public boolean contentExists;
    }
}
