## 单色 v0.1.0

首个公开版本：为多亲 Qin2（Android 9，API 28）打造的极简单色本地音乐播放器与可选桌面启动器。

### 本版内容

- 原创单色首页与六项菜单：音乐、相机、录音、遥控、文件、设置。
- 本地 MP3 / FLAC 扫描，按歌曲或文件夹浏览，点击即播放。
- 播放 / 暂停、上一首 / 下一首、拖动进度、播放队列、随机、列表循环、单曲循环。
- Media3 后台播放、通知栏媒体控制、音频焦点、耳机拔出处理与息屏播放。
- 设置中可重新扫描、打开系统主屏幕应用设置、切回系统桌面，以及查看关于与开源许可。

### 请先阅读

- **相机、录音、遥控是占位项**：点击只显示“暂未开放，后续版本提供”，v0.1 不提供对应功能，也不申请对应权限。
- v0.1 只承诺在多亲 Qin2（Android 9）真机上的验收结果，不保证所有 Android 9+ 设备都能通过。
- 本版本不含在线音乐、视频、下载、歌词、均衡器、音效、投屏、彩色封面或云同步。
- 应用不申请 `INTERNET` 权限；没有广告、统计或遥测。

### 安装与校验

下载 `monotone-v0.1.0.apk` 与 `SHA256SUMS.txt`，可执行：

```powershell
Get-FileHash .\monotone-v0.1.0.apk -Algorithm SHA256
```

然后与 `SHA256SUMS.txt` 中的值比对。签名证书指纹会在 Actions 运行摘要中给出。

完整源码对应标签 `v0.1.0`，许可证为 GPL-3.0-only。使用说明、隐私说明与已知限制见仓库 [README](https://github.com/Lycoreco-neneko/monotone/blob/main/README.md) 与 [CHANGELOG](https://github.com/Lycoreco-neneko/monotone/blob/main/CHANGELOG.md)。
