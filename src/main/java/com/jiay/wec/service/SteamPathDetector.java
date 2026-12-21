package com.jiay.wec.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 跨平台 Steam 安装路径自动检测
 *
 * Windows:  注册表 + 盘符扫描
 * Linux:    ~/.steam/steam, ~/.local/share/Steam, /opt/steam 等
 * macOS:    ~/Library/Application Support/Steam, ~/.steam/steam
 */
public class SteamPathDetector {

    /** Steam Workshop 内容目录（431960 是 Wallpaper Engine 的 AppID） */
    public static final String CONTENT_APP_ID = "431960";

    private static final String OS = System.getProperty("os.name", "").toLowerCase();

    /**
     * 检测 Steam 安装路径
     * 返回 { configDir, contentDir, steamDir } 或 null 表示未找到
     */
    public static DetectedPaths detect() {
        String steamDir = null;

        if (isWindows()) {
            // Windows: 先查注册表，再查盘符
            steamDir = queryRegistry();
            if (steamDir == null) {
                steamDir = guessWindowsPaths();
            }
        } else if (isMac()) {
            steamDir = guessMacPaths();
        } else if (isLinux()) {
            steamDir = guessLinuxPaths();
        }

        if (steamDir == null || steamDir.isEmpty()) {
            return null;
        }

        // 构造壁纸配置目录（Steam 根目录下的子路径）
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

    public static boolean isWindows() {
        return OS.contains("windows");
    }

    public static boolean isMac() {
        return OS.contains("mac") || OS.contains("darwin");
    }

    public static boolean isLinux() {
        return OS.contains("nux") || OS.contains("nix") || OS.contains("aix");
    }

    // =============== Windows 检测 ===============

    /**
     * 查 Windows 注册表找 Steam 安装路径
     */
    private static String queryRegistry() {
        if (!isWindows()) return null;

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

    private static String readRegistry(String regPath, String valueName) {
        try {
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
                        if (line.startsWith(valueName)) {
                            int idx = line.indexOf("REG_SZ");
                            if (idx >= 0) {
                                String after = line.substring(idx + "REG_SZ".length()).trim();
                                if (!after.isEmpty()) return after;
                            }
                            int idx2 = line.indexOf("REG_EXPAND_SZ");
                            if (idx2 >= 0) {
                                String after = line.substring(idx2 + "REG_EXPAND_SZ".length()).trim();
                                if (!after.isEmpty()) return after;
                            }
                        }
                    }
                }
                p.waitFor();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * 猜测 Windows 盘符上的常见 Steam 路径
     */
    private static String guessWindowsPaths() {
        List<String> roots = new ArrayList<>();
        File[] files = File.listRoots();
        if (files != null) {
            for (File f : files) {
                roots.add(f.getAbsolutePath().replace("\\", "").replace("/", "")); // "C:"
            }
        }

        String[] templates = {
                "%s:\\Program Files (x86)\\Steam",
                "%s:\\Program Files\\Steam",
                "%s:\\Steam",
                "%s:\\Games\\Steam",
                "%s:\\Program Files (x86)\\Valve\\Steam"
        };

        for (String drive : roots) {
            for (String tpl : templates) {
                String candidate = String.format(tpl, drive);
                if (isSteamDir(candidate)) return candidate;
            }
        }
        return null;
    }

    // =============== Linux 检测 ===============

    /**
     * 猜测 Linux 常见 Steam 路径
     */
    private static String guessLinuxPaths() {
        String home = System.getProperty("user.home", "");
        String[] templates;
        if (home != null && !home.isEmpty()) {
            templates = new String[]{
                    home + "/.steam/steam",
                    home + "/.local/share/Steam",
                    home + "/.steam",
                    "/opt/steam",
                    "/usr/games/steam",
                    "/usr/local/games/steam",
                    "/var/games/steam"
            };
        } else {
            templates = new String[]{
                    "/opt/steam",
                    "/usr/games/steam",
                    "/usr/local/games/steam",
                    "/var/games/steam"
            };
        }

        for (String candidate : templates) {
            if (isSteamDir(candidate)) return candidate;
        }
        return null;
    }

    // =============== macOS 检测 ===============

    /**
     * 猜测 macOS 常见 Steam 路径
     */
    private static String guessMacPaths() {
        String home = System.getProperty("user.home", "");
        if (home == null || home.isEmpty()) return null;

        String[] templates = {
                home + "/Library/Application Support/Steam",
                home + "/.steam/steam",
                home + "/.steam"
        };

        for (String candidate : templates) {
            if (isSteamDir(candidate)) return candidate;
        }
        return null;
    }

    // =============== 公共工具 ===============

    /**
     * 判断一个目录是否真的是 Steam 根目录
     * 验证点：steamapps 子目录存在，或者（Windows 下 Steam.exe 存在）
     */
    private static boolean isSteamDir(String path) {
        File dir = new File(path);
        if (!dir.isDirectory()) return false;
        // 优先验证 steamapps 子目录
        File steamapps = new File(dir, "steamapps");
        if (steamapps.isDirectory()) return true;
        // Windows 下额外检查 Steam.exe
        if (isWindows() && new File(dir, "Steam.exe").exists()) return true;
        return false;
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
