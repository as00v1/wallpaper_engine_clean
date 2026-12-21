# Wallpaper Engine Clean 🖼️

> 一个可视化的 **Wallpaper Engine 订阅文件清理工具**，基于 Spring Boot 构建，通过 Web 界面扫描、对比并安全删除已取消订阅的壁纸缓存，一键释放磁盘空间。

---

## 🎯 为什么需要它？

使用 Wallpaper Engine 时，取消订阅后 Steam 会**延迟自动删除**对应的订阅文件，而且这个机制**有时会失效**——日积月累，那些"幽灵缓存"会悄悄占据几个 G 甚至几十 G 的磁盘空间。

本工具通过对比 Steam 的订阅清单（`workshopcache.json`）和本地磁盘目录（`workshop/content/431960`），精准识别哪些是"已取消订阅但未清理"的壁纸，让你可视化地选择并批量删除。

---

## ✨ 功能特性

| 特性 | 说明 |
|------|------|
| 🔍 **自动检测** | 从 Windows 注册表 + 常见默认路径自动定位 Steam 安装目录 |
| 📊 **可视化对比** | 仪表盘展示总占用 / 已订阅 / 可清理 的数量、大小、占比进度条 |
| 📋 **列表分页** | 支持 10 / 20 / 50 / 100 条每页，页码跳转、智能省略号 |
| 🔖 **过滤器** | 一键切换「全部 / 已订阅 / 可清理」三种视图 |
| ✅ **批量选择** | 支持全选当前页 / 全选过滤结果 / 清空选择 |
| 🗑️ **安全删除** | 只允许删除已取消订阅的壁纸，且带路径穿越防护 |
| 🔄 **删除后自动刷新** | 删除完成自动重新扫描，数据保持最新 |

---

## 🛠️ 技术栈

| 组件 | 技术 |
|------|------|
| 后端框架 | Spring Boot 2.7.18 |
| JSON 解析 | fastjson2 2.0.53 |
| 构建工具 | Maven 3.x |
| JDK | Java 8+ |
| 前端 | 原生 HTML / CSS / JavaScript（无任何框架依赖） |

---

## 🚀 快速开始

### 环境要求

- Windows（自动检测功能基于 Windows 注册表，其他操作系统请手动填写路径）
- JDK 1.8+
- Maven 3.x（或直接用打包好的 jar）

### 方式一：直接运行 jar

```bash
# 打包
mvn clean package -DskipTests

# 启动（默认端口 18080）
java -jar target/wallpaper-engine-clean.jar

# 自定义端口
java -jar target/wallpaper-engine-clean.jar --server.port=9090
```

### 方式二：开发模式

```bash
mvn spring-boot:run
```

### 使用流程

1. 浏览器访问 **http://localhost:18080**
2. 点击 **✨ 自动检测 Steam 路径**（或手动填入两个路径）
3. 点击 **🔍 开始扫描**
4. 查看统计仪表盘，用过滤器切换到「可清理」
5. 勾选要删除的壁纸 → 点击 **🗑️ 删除所选** → 确认弹窗 → 完成

---

## 📂 项目结构

```
wallpaper-engine-clean/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/jiay/wec/
    │   ├── MainApplication.java              # Spring Boot 启动类
    │   ├── controller/
    │   │   └── WallpaperController.java       # REST API + 首页路由
    │   ├── model/
    │   │   ├── ApiResponse.java               # 通用响应封装
    │   │   ├── ScanResult.java                # 扫描汇总（含格式化）
    │   │   └── Wallpaper.java                 # 壁纸实体
    │   └── service/
    │       ├── SteamPathDetector.java         # Steam 路径自动检测（注册表 + 默认路径）
    │       └── WallpaperService.java          # 扫描 / 统计 / 递归删除核心逻辑
    └── resources/
        ├── application.yml                    # 端口、默认路径配置
        └── static/index.html                  # Web 可视化页面（原生前端）
```

---

## 🔌 API 接口

所有接口返回统一格式：

```json
{ "success": true, "message": "ok", "data": { ... } }
```

### 1. 自动检测 Steam 路径

```http
GET /api/auto-detect
```

**响应：**

```json
{
  "success": true,
  "data": {
    "found": true,
    "steamDir": "E:\\Program Files (x86)\\Steam",
    "configDir": "E:\\Program Files (x86)\\Steam\\steamapps\\common\\wallpaper_engine\\bin",
    "contentDir": "E:\\Program Files (x86)\\Steam\\steamapps\\workshop\\content\\431960",
    "configExists": true,
    "contentExists": true
  }
}
```

### 2. 获取默认配置

```http
GET /api/defaults
```

### 3. 扫描壁纸目录

```http
POST /api/scan
Content-Type: application/json

{
  "configDir": "E:\\...\\wallpaper_engine\\bin",
  "contentDir": "E:\\...\\workshop\\content\\431960"
}
```

### 4. 批量删除

```http
POST /api/delete
Content-Type: application/json

{
  "contentDir": "E:\\...\\workshop\\content\\431960",
  "ids": ["123456789", "987654321"]
}
```

> ⚠️ **安全机制**：`ids` 只接受纯目录名，禁止 `..`、`/`、`\` 等路径穿越字符；删除前会再次校验目标路径必须位于 `contentDir` 之下。

---

## ⚙️ 配置说明

编辑 `src/main/resources/application.yml`：

```yaml
server:
  port: 18080

app:
  # 预置默认路径（启动时页面自动填入，留空则每次手动输入）
  default-config-dir: "E:\\Program Files (x86)\\Steam\\steamapps\\common\\wallpaper_engine\\bin"
  default-content-dir: "E:\\Program Files (x86)\\Steam\\steamapps\\workshop\\content\\431960"
```

也可以用命令行参数覆盖：

```bash
java -jar target/wallpaper-engine-clean.jar \
  --server.port=18080 \
  --app.default-config-dir="E:\\...\\bin" \
  --app.default-content-dir="E:\\...\\431960"
```

---

## 🛡️ 安全设计

- **路径穿越防护**：三层校验（白名单字符 → normalize → startsWith 二次确认），杜绝 `../../` 逃逸
- **订阅状态校验**：前端 UI 和后端接口均限制只能删除 `subscribed=false` 的壁纸
- **纯本机工具**：仅监听 `localhost:18080`，无认证风险暴露面小
- **无敏感配置**：代码库不含任何数据库密码、API Key 等凭据

---

## 📝 License

MIT
