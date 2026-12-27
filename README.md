# 单色 · MonoTone

一款为 Android 9 及以上设计的极简单色本地 MP3 / FLAC 音乐播放器与桌面启动器。

项目目标设备为多亲 Qin2（约 5.05 英寸、1440×576、Android Go 9、2GB 级低内存）。界面参考早期嵌入式 MP3 固件的单色主菜单：黑底、冷白前景、单色图标、左侧单列入口、低信息密度。名称、图标与界面素材均为原创，不使用原帖应用的名称、图标、截图或代码。

> **v0.1.1 状态**：源码与调试构建已通过编译、7 项单元测试和 Qin2 真机主要验收；逐项证据及未覆盖项见 [Qin2 验收记录](docs/qin2-acceptance.md)。相机、录音、遥控是**占位项**，点击只显示“暂未开放，后续版本提供”。
>
> 发布签名密钥、Actions Secrets 与 GitHub Release 尚未配置；按 [发布签名指南](docs/release-signing.md) 完成后推送 `v0.1.1` 标签即可自动生成签名 APK 并发布。

## 界面

| 首页（Qin2 实机） | 播放页（Qin2 实机） |
|---|---|
| ![单色首页](docs/images/qin2-home.png) | ![播放页](docs/images/qin2-player.png) |

## v0.1.1 功能

- **首页**：固定顺序的六项菜单——音乐、相机、录音、遥控、文件、设置；左上状态区显示标题、时间、日期和单色电池图标。
- **音乐**：扫描并列出设备上的本地 MP3 / FLAC；可按歌曲或文件夹浏览，显示标题、歌手、专辑、时长等 MediaStore 元数据。
- **文件**：只列出包含 MP3 / FLAC 的文件夹，点进文件夹后点击音频即播放。
- **播放**：播放、暂停、上一首、下一首、拖动进度、播放队列、随机播放、顺序 / 列表循环 / 单曲循环。
- **后台播放**：Media3 `MediaSessionService` 提供通知栏媒体控制和系统媒体按键；处理音频焦点、耳机拔出（audio becoming noisy）与本地唤醒锁。
- **隐藏状态栏与禁用下拉（默认开启）**：在“设置 → 界面”中点击授权引导，并在系统“设置 → 无障碍”中启用“单色前台界面拦截”服务。单色位于前台时，顶层不透明拦截层用界面背景覆盖系统状态栏并消费状态栏触摸：状态栏图标不可见，不能下拉或点击；关闭开关、切到其他应用或撤销无障碍服务后立即恢复系统状态栏。服务不读取屏幕内容、不执行手势或按键。
- **屏蔽三段键（默认开启，仅三键模式）**：系统导航为“多任务、桌面、返回”三键模式时，单色位于前台时用无障碍顶层不透明拦截层覆盖底部三键并拦截点击；关闭开关、切到后台或撤销服务后恢复。系统为全屏手势时开关不生效，设置页会显示“当前为全屏手势 · 无法屏蔽三段键”的提示。
- **应用内切换动画（默认关闭）**：设置页可开启；关闭时单色内部页面立即切换，开启时使用轻量淡入淡出。系统设置、浏览器等外部页面不受影响。
- **设置**：重新扫描本地音乐、打开系统“主屏幕应用”设置、退出当前桌面（切回系统桌面）、关于与开源许可。
- **桌面角色**：可由用户在系统界面中把单色设为默认主屏幕；应用不会、也不能在后台偷偷设置自己为默认桌面。v0.1 没有隐藏入口。
- **隐私**：不申请 `INTERNET`、`ACCESS_NETWORK_STATE`，无广告、统计、遥测或云同步。详见 [隐私说明](docs/privacy.md)。

### 已知限制

- 仅支持 MP3、FLAC 两种本地格式；不承诺冷门编码、多声道或极端高规格 FLAC。
- v0.1 只承诺在多亲 Qin2（Android 9，API 28）真机上验收通过；其他 Android 9+ 机型未逐一验证。
- 相机、录音、遥控尚未实现，只是外观一致的占位入口，不申请对应权限。
- 不包含在线音乐、视频、下载、歌词、均衡器、音效、投屏、彩色封面或云同步。
- 不保存上次播放队列或播放位置；进程被系统回收后需要重新点歌。
- 通知栏在 Android 13+ 需要用户授予通知权限；拒绝后播放服务仍可工作，但系统可能不在通知栏展示媒体控件。
- 项目页面、许可全文按钮会调用外部浏览器打开网页；应用本身没有网络权限。
- “禁用下拉状态栏”只在单色位于前台时生效，必须由用户在系统无障碍设置中启用对应服务；它不会拦截来电界面、系统对话框或电源菜单等系统强制界面。无障碍服务本身属于敏感权限，系统会显示标准风险提示。
- “屏蔽三段键”只在系统三键导航模式下生效。Qin2 的全屏手势由系统输入层处理，实测无障碍顶层窗口、沉浸模式和按键过滤都无法拦截，因此 v0.1.1 明确不屏蔽全屏手势，也不采用屏幕固定、设备所有者或 root 方案。

完整需求与设计见 [v0.1 需求与设计草案](docs/v0.1-spec.md)，真机验收记录见 [Qin2 验收记录](docs/qin2-acceptance.md)，版本变更见 [CHANGELOG](CHANGELOG.md)。

## 技术方案

- Kotlin，AGP 9.5.3 内置 Kotlin 支持，Gradle Wrapper 9.8.0；
- `minSdk = 28`，`compileSdk = 37`，`targetSdk = 37`；
- 轻量 XML Views + ViewBinding，不使用 Compose、AppCompat 或 Material Components；
- AndroidX Media3 ExoPlayer / MediaSession 1.9.5 负责解码、播放队列、音频焦点、后台播放和通知栏控制；
- FLAC 使用 Media3 自带 FLAC 提取器 + Android 9 平台 FLAC 解码器，不打包额外 ffmpeg 或原生扩展；
- 媒体库使用系统 `MediaStore`，不维护独立文件索引；
- 状态栏与三键模式下的底部三键拦截使用 `AccessibilityService` + `TYPE_ACCESSIBILITY_OVERLAY` 顶层窗口；配置 `canRetrieveWindowContent=false`，不调用读取节点、执行手势或按键的接口。普通 `TYPE_APPLICATION_OVERLAY` 位于状态栏窗口下方，已在 Qin2 上实测无法阻止下拉，因此没有保留普通悬浮窗方案；全屏手势模式下不创建底部拦截层；
- 应用内页面切换动画由 `BaseActivity` 对单色内部 `startActivity` / `finish` 统一应用 0ms 或系统淡入淡出过渡，偏好保存在本地；
- 列表使用 AndroidX RecyclerView 1.4.0，核心工具使用 AndroidX Core KTX 1.17.0。

## 构建

前置条件：

- JDK 17 或更新版本（本地验证使用 JDK 25）；
- Android SDK Platform 37 与 Build-Tools 36.0.0（更高版本通常也可）；
- 设置 `ANDROID_HOME`，或在仓库根目录创建被 `.gitignore` 忽略的 `local.properties`：

```properties
sdk.dir=C\:\\English\\Sdk
```

Windows：

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

Linux / macOS：

```bash
./gradlew testDebugUnitTest assembleDebug
```

调试 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。安装到已授权调试的 Qin2：

```powershell
adb -s Qin2SM1911005203 install -r app\build\outputs\apk\debug\app-debug.apk
adb -s Qin2SM1911005203 shell am start -n io.github.lycoreco_neneko.monotone/.MainActivity
```

首次进入音乐或文件时会请求读取音频权限；首次进入播放页时，Android 13+ 会请求通知权限。也可以手动把测试音频放到 `/sdcard/Music/` 后重新扫描。

“禁用下拉状态栏”和“屏蔽三段键”默认开启，但首次使用需要在单色“设置 → 界面”中点击“启用‘单色前台界面拦截’服务”，然后到系统“设置 → 无障碍 → 已下载的服务”中开启服务并确认系统提示。屏蔽三段键还需要系统导航为三键模式；全屏手势模式不支持。Android 9 实测路径见 [Qin2 验收记录](docs/qin2-acceptance.md)。

## 项目结构

```text
app/src/main/
├── AndroidManifest.xml
├── java/io/github/lycoreco_neneko/monotone/
│   ├── MainActivity.kt              # 单色首页与六项菜单
│   ├── MonoToneApp.kt               # 应用前后台生命周期与界面拦截层同步
│   ├── PlaceholderActivity.kt       # 相机 / 录音 / 遥控占位页
│   ├── LibraryActivity.kt           # 音乐、文件夹、文件列表共用页面
│   ├── PlayerActivity.kt            # 播放页
│   ├── QueueActivity.kt             # 播放队列
│   ├── SettingsActivity.kt          # 重新扫描、主屏幕设置、关于
│   ├── AboutActivity.kt / LicensesActivity.kt
│   ├── data/                        # Track、MediaRepository
│   ├── playback/                    # Media3 服务、控制器连接、媒体项
│   ├── system/                      # 无障碍界面拦截服务与开关状态
│   ├── ui/                          # 自定义电池视图、适配器、基础 Activity、动画偏好
│   └── util/                        # 权限、主屏幕角色、文本格式化
└── res/                             # 单色主题、布局、矢量图标、字符串
```

单元测试位于 `app/src/test/`，当前覆盖时长格式化、MP3 / FLAC 筛选、文件夹路径提取等纯 Kotlin 规则。

## 自动构建与发布

- [CI 工作流](.github/workflows/ci.yml)：每次推送到 `main` 或提交 Pull Request 时运行单元测试、构建调试 APK、检查最终 APK 不含 `INTERNET` 权限，并上传调试 APK 与测试报告。
- [发布工作流](.github/workflows/release.yml)：推送形如 `v0.1.1` 的语义化标签时，使用 GitHub Actions Secrets 中的发布密钥构建签名 release APK，校验签名与权限，生成 SHA-256 校验和并发布到 GitHub Releases。
- 仓库不保存签名密钥或密码。如何生成专用发布密钥、配置 Secrets 和打标签见 [发布签名指南](docs/release-signing.md)。

## 许可

本项目代码采用 [GNU General Public License v3.0 only](LICENSE)（SPDX：`GPL-3.0-only`）。发布 APK 对应的完整源码通过版本标签提供。

第三方组件保留各自许可证：AndroidX Media3 / ExoPlayer、AndroidX Core / RecyclerView、Kotlin 标准库采用 Apache License 2.0。应用内“设置 → 关于单色 → 开源许可”也会列出这些组件。

本项目与多亲、原帖作者及 Google 均无隶属关系。
