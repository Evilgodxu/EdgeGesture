# 边缘手势

<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="96" alt="边缘手势" />

**一款基于 Android 无障碍服务的应用：边缘手势、背面双击、扩展面板、启动拦截等。**

[English](README.md) | **简体中文**

![Release](https://img.shields.io/github/v/release/Evilgodxu/EdgeGesture?style=flat-square&color=4f46e5)
![License](https://img.shields.io/badge/license-AGPL--3.0-blue)
![Platform](https://img.shields.io/badge/platform-Android-brightgreen)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-purple)
![AGP](https://img.shields.io/badge/AGP-9.5.3-blue)
![Gradle](https://img.shields.io/badge/Gradle-9.9.4-blue)
![Compose BOM](https://img.shields.io/badge/Compose%20BOM-2026.12.00-blue)
![minSdk](https://img.shields.io/badge/minSdk-34-orange)
![targetSdk](https://img.shields.io/badge/targetSdk-37-orange)

</div>

**边缘手势（EdgeGesture）** 让你用边缘滑动与点击、或双击手机背部来操作手机，从扩展面板一键启动应用，并支持拦截不需要的应用启动。

## 特性

### 边缘手势

- **三侧触发**：左侧、右侧和底部边缘各自独立的触发区
- **每侧最多 3 段**：每个分段拥有独立的一套操作
- **每段 9 个操作**：三个方向的滑动与长按滑动，外加单击 / 双击 / 长按
- **自定义触发区**：边缘宽度、高度 / 位置百分比与段数，实时预览
- **分段间距**：分段之间留出的缝隙可调，触发区、触发反馈与小白条同步
- **二次滑动**：全屏或横屏模式下需连续滑动两次方可触发
- **震动反馈**：触发时震动
- **触发反馈**：按住边缘时叠加一层柔光，松手淡出，宽度、颜色与透明度均可调；启用分段后每段可独立配色
- **底部小白条**：与系统手势条同款的常驻提示条，可调宽度、高度、底部间距与颜色；沿底边滑动时提示条跟随偏移，松手回弹；启用分段后按底边真实分段排布，仅被按下的那一段跟随位移
- **触发区管理**：可隐藏触发区、在最近任务列表中隐藏本应用，输入法弹出时自动禁用触发区
- **统计**：手势触发次数与启动拦截次数，支持 1 日、7 日、30 日周期

### 背面双击

通过加速度计传感器检测手机背面双击动作，采用启发式信号处理算法识别敲击。

- **灵敏度**（1–10）与**检测范围**（1–10）可调
- **工作模式**：始终激活、熄屏激活、亮屏激活
- **充电时暂停**检测，减少误触
- 可绑定单个操作，取自与边缘手势相同的操作列表

### 快捷操作

| 分类 | 支持操作 |
| --- | --- |
| 系统导航 | 返回、主页键、任务键、上一个应用 |
| 媒体 | 上一曲、下一曲 |
| 系统 | 手电筒、语音助手、电源菜单、锁屏、截屏 |
| 窗口 | 小窗模式 |
| 面板 | 扩展面板 |
| 快捷入口 | 支付宝扫一扫、微信扫一扫 |
| 应用 | 启动应用——可绑定任意已安装应用作为目标 |
| 其他 | 延时提醒（自定义分钟数）、无 |

### 扩展面板

- **系统控制**：屏幕亮度（经 `WRITE_SETTINGS` 写入，换算沿用 AOSP 同款 HLG 伽马曲线）、闹钟 / 铃声 / 媒体音量滑块
- **应用快捷方式**：8 个槽位，点击即可快速启动
- **小窗启动**：每个槽位可单独开关，以小窗（自由窗口）模式启动
- **图标缓存**：扫描应用列表时缓存图标

### 启动拦截

基于无障碍服务，可选结合 **Shizuku**。

- 全局开关加逐条规则开关；每条规则包含可选的**启动者**与必填的**被启动者**应用（均填包名，按子串匹配）
- 仅在手势服务本身启用时生效
- **拦截时机**：立即、稍缓（500 ms）、延迟（1000 ms）
- 拦截时切回启动者应用
- **终止启动者**：每次触发都终止（防呆保护：连续最多 5 次，随后冷却 15 秒）
- 可选**终止被启动者**进程，并控制是否允许终止系统应用
- 进程终止依赖 Shizuku，无 Shizuku 时该能力不生效；页面会提示 Shizuku 未安装、未启动或未授权

### 应用切换黑名单

- 过滤切换到上一个应用时无需显示的应用
- 首次启动自动加入系统应用与本应用；权限感知，`QUERY_ALL_PACKAGES` 不可用时提供 `PackageManager` + `<queries>` 兜底
- 监听应用安装 / 卸载并自动更新

### 设置

- **主题模式**：浅色、深色或跟随系统，切换带圆形揭示过渡
- **语言**：简体中文、English 或跟随系统；应用内热切换，无需重建 Activity，冷启动按持久化语言直接生效
- **手势配置**：导入 / 导出 JSON 文件，覆盖边缘手势、背面双击、触发区选项、边缘外观与启动拦截规则
- **捐赠打赏**、**关于**（作者 / 版本号 / 项目链接），以及分享当日崩溃日志的 **`[日志]`** 入口

### 权限管理

权限卡片列在主页面并显示各自的授权状态，全部授权后整组自动收起。点击卡片会打开系统页面并启动 500 ms 轮询，授权后立即刷新状态并把应用带回前台。按功能划分：

- **无障碍服务**：实现系统级手势操作
- **悬浮窗**：手势触发区与扩展面板
- **通知**：保持手势服务后台运行
- **省电优化**：忽略电池优化以保持存活
- **查询已安装应用**：完整扫描应用列表
- **修改系统设置**：扩展面板的亮度滑块

### 应用内更新

应用回到前台时检查更新（每日最多一次）；单列布局下点击版本号还可手动检查。通过 OkHttp 请求 GitHub Releases API，用 `DownloadManager` 将 APK 下载到应用私有目录，经 `FileProvider` 拉起安装；仅当 APK 的 SHA-256 与 GitHub 公布的摘要一致时才安装，否则丢弃文件。

### 崩溃日志

未捕获异常与已捕获异常按天写入应用专属外部目录下的日志文件，仅保留最近 3 天。

## 技术栈

| 类别 | 技术 |
| --- | --- |
| 语言 | Kotlin 2.5.0 |
| UI | Jetpack Compose（BOM 2026.12.00）+ Material 3 |
| 自适应布局 | androidx.window 1.5.1 + material3-adaptive 1.3.0 |
| 依赖注入 | 手动 `AppContainer` 容器 + 构造注入 |
| 导航 | Navigation 3 —— `navigation3-runtime` / `navigation3-ui` 1.2.2（类型安全 `NavKey`） |
| 状态 | DataStore Preferences 1.3.0 + StateFlow |
| 权限 | Shizuku 13.1.5 + 自定义 `UserService`（AIDL） |
| 网络 | OkHttp 5.5.1 |
| 序列化 | kotlinx.serialization 1.13.0 |
| Hidden API 绕过 | hidden-api-bypass 6.2（小窗窗口模式） |
| 构建 | AGP 9.5.3、Gradle 9.9.4、refreshVersions、JDK 21 |

## 项目结构

```
.
├── app/src/
│   ├── main/
│   │   ├── aidl/com/edgegesture/evilgodxu/service/   # ICommandService（Shizuku UserService）
│   │   ├── kotlin/com/edgegesture/evilgodxu/
│   │   │   ├── App.kt / AppContainer.kt      # Application + 手动 DI 容器
│   │   │   ├── AppUiState.kt / MainViewModel.kt
│   │   │   ├── data/
│   │   │   │   ├── app/             # AppRepository（应用列表 + 图标缓存）
│   │   │   │   ├── config/          # GestureConfigTransfer（导入 / 导出）
│   │   │   │   ├── gesture/         # 手势 / 扩展面板设置、统计仓库
│   │   │   │   ├── launchblock/     # 启动拦截规则
│   │   │   │   ├── permission/      # PermissionMonitor
│   │   │   │   ├── repository/      # 设置 / 更新检查仓库与 DataStore 实现
│   │   │   │   ├── settings/        # 应用级设置（主题、语言）
│   │   │   │   └── shizuku/         # ShizukuManager
│   │   │   ├── log/                 # CrashLogManager
│   │   │   ├── navigation/          # Screen（NavKey 路由）+ NavGraph（Navigation 3）
│   │   │   ├── screens/
│   │   │   │   ├── gesture/         #   主页 + 边缘配置
│   │   │   │   │   ├── assembly/    #   布局组装器
│   │   │   │   │   ├── component/   #   页面组件
│   │   │   │   │   └── service/     #   无障碍服务 + 悬浮 UI
│   │   │   │   │       └── expandpanel/
│   │   │   │   ├── backtap/ blacklist/ expandpanel/
│   │   │   │   ├── launchblock/
│   │   │   │   └── settings/        #   以上页面均为 assembly/ + component/ 结构
│   │   │   ├── service/             # CommandUserService
│   │   │   ├── ui/
│   │   │   │   ├── adaptive/        # 按窗口容器尺寸计算窗口尺寸类
│   │   │   │   ├── component/       # AppTopBar / SectionCard / SwitchRow / SliderTrack
│   │   │   │   └── theme/           # 配色令牌 + 主题
│   │   │   ├── update/              # UpdateChecker / Downloader / ViewModel / Dialog
│   │   │   └── utils/localization/  # 应用内多语言管理
│   │   └── res/                     # 资源（values / values-en）
│   └── test/kotlin/                 # 单元测试（纯逻辑与状态持有者）
├── gradle/
│   ├── libs.versions.toml           # 版本目录
│   └── wrapper/
├── AGENTS.md
├── LICENSE
├── NOTICE
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## 架构

状态向下流动、事件向上传递：`DataStore ⇄ Repository ⇄ ViewModel ⇄ UiState ⇄ Composable`。

- **手动 DI**：`App` 在 `onCreate` 构造唯一的 `AppContainer`，按需提供设置、更新检查、应用、手势统计四个仓库，以及配置导入导出、本地化管理器与应用版本号。Activity 经 `viewModelFactory` + `initializer` 取用，页面与无障碍服务经 `Context.appContainer` 访问器取用；不引入 Hilt / Koin / Dagger。
- **应用级状态**：主题、语言与版本号由 Activity 作用域的 `MainViewModel` 聚合为 `AppUiState`，经 `LocalMainViewModel` 下发，界面层不直连数据源。
- **页面级状态**：每个 `{Screen}ViewModel` 持有 `MutableStateFlow<{Screen}UiState>` 并只暴露不可变 `StateFlow`，经 `rememberViewModelStoreNavEntryDecorator()` 绑定到 Navigation 3 导航条目。
- **页面组织**：`{Screen}.kt` 只做骨架（ViewModel 连接、尺寸类、副作用），布局装配下放 `assembly/`，按业务语义分组的组件放 `component/`；跨页共享组件 `AppTopBar`、`SectionCard`、`SwitchRow`、`SliderTrack`、`ColorPickerDialog` 位于 `ui/component/`。
- **手势运行时**在 `screens/gesture/service/`：`EdgeGestureAccessibilityService` 检测边缘滑动、边缘点击与背部敲击，并通过 `AccessibilityActionExecutor` 派发操作。各悬浮 UI（边缘触发区、扩展面板）由各自的窗口管理器以系统窗口形式承载，多数以 `ComposeView` 渲染，并由无障碍服务统一协调；`EdgeFeedbackOverlayManager` 以 `TYPE_APPLICATION_OVERLAY` 承载触发反馈与小白条，缺少悬浮窗权限时退回无障碍悬浮层。`ImeTouchGate` 在输入法可见时关闭触发区触摸。

设置通过 DataStore 持久化（`settings`、`gesture_settings`、`launch_block`），统计按日计数存储并派生为 `Flow`。可选的系统级操作——结束应用进程、小窗窗口——经由 Shizuku 的 `CommandUserService` 或 hidden API 绕过完成；Shizuku 不可用时相关能力不生效。

## 快速开始

### 环境要求

- JDK 21
- Android Studio（建议最新稳定版）
- 包含 API 37（`compileSdk`）的 Android SDK

### 构建

```bash
git clone https://github.com/Evilgodxu/EdgeGesture.git
cd EdgeGesture

# 调试包
./gradlew assembleDebug

# 发布包（需先配置签名，见下文）
./gradlew assembleRelease
```

APK 输出为 `app/build/outputs/apk/` 下的 `EdgeGesture-<版本号>-arm64.apk`，仅构建 `arm64-v8a` ABI。Release 构建经 AGP 的 `optimization` 开关同时启用代码优化与优化型资源缩减；lint 存在错误时构建失败。

### 发布签名

Release 构建从项目根目录的 `local.properties` 读取签名凭据：

```properties
KEYSTORE_PASSWORD=你的签名库密码
KEY_ALIAS=your_key_alias
KEY_PASSWORD=你的别名密码
```

签名库文件默认位于项目根目录 `jh.keystore`（如需调整请修改 `app/build.gradle.kts` 中的 `storeFile`）。两个文件均已被 git 忽略，请勿提交。

## License

[AGPL-3.0](LICENSE) © 2026 Evilgodxu
