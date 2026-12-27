# Qin2 真机验收记录

- 日期：2026-12-27
- 应用：单色 v0.1.0（versionCode 1），调试构建，包名 `io.github.lycoreco_neneko.monotone`
- 调试 APK：`MonoTone-v0.1.0-debug.apk`，SHA-256 `A114F63209813A74985A11FC2875918FE2C67367A2BE1CCF4CD6167C18A1CD6B`
- 单元测试：7 项通过，0 失败（`TrackFormatTest` 4 项、`QueueOrderTest` 3 项）
- 发布状态：尚未生成签名密钥、配置 Actions Secrets、创建版本标签或 GitHub Release

## 测试环境

| 项目 | 实测值 |
|---|---|
| 设备 | 多亲 Qin2，型号 `Qin_2` / `SM1911005203`，ADB 序列号 `Qin2SM1911005203` |
| 系统 | Android 9，API 28 |
| 屏幕 | 物理分辨率 576×1440，密度 296，竖屏锁定 |
| ABI | `armeabi-v7a,armeabi` |
| 原默认桌面 | `com.duoqin.launcher/.activity.LauncherActivity`（多亲桌面） |
| 测试结束状态 | 已恢复多亲桌面为默认主屏幕；媒体音量恢复为 0；测试音频已删除并清理 MediaStore 记录 |

测试音频由 ffmpeg 从 SoundHelix 的公开示例曲目生成，含中文标题、歌手、专辑元数据：10 秒 FLAC、12 秒 MP3、7 秒 MP3、6 秒 FLAC 和 6 分 12 秒 MP3（用于后台、息屏和焦点测试）。临时放在 `/sdcard/Music/MonoToneTest/` 与 `/sdcard/Music/MonoToneTestSub/`，验收后全部移除。设备原 `/sdcard/Music` 为空。

## 逐项结果

| 验收项 | 结果 | 证据与说明 |
|---|---|---|
| 安装、启动；系统主屏幕选择器显示单色 | 通过 | `pm install -r` 返回 `Success`；首页正常启动；系统“设置 → 默认应用 → 主屏幕应用”列出“多亲桌面”和“单色”。 |
| 设为默认桌面后按 Home 返回；可从系统界面切回 | 通过 | 在系统界面选择“单色”后，`cmd package resolve-activity … HOME` 返回 `io.github.lycoreco_neneko.monotone/.MainActivity`；在设置页按 Home 键返回单色首页。设置页“退出当前桌面”在默认状态下打开系统设置并提示选择其他桌面，**不会静默撤销或修改默认角色**。最后在系统界面切回“多亲桌面”，默认角色已恢复。非默认状态下点击“退出当前桌面”会回到系统桌面。 |
| 首页六项顺序、风格与留白 | 通过 | 截图见 [Qin2 首页](images/qin2-home.png)。界面树顺序为音乐、相机、录音、遥控、文件、设置；每行高 118px（约 64dp），图标 28dp，左侧对齐；内容结束于 y≈937px，底部保留约 500px 黑底留白。 |
| 占位项反馈与权限 | 通过 | 相机、录音、遥控均显示“暂未开放，后续版本提供”和各自说明；未申请 CAMERA、RECORD_AUDIO 等权限，点击时不触发权限弹窗。 |
| 本地扫描 MP3 / FLAC | 通过 | MediaStore 扫描到 4 首测试曲目，加入长曲目并重新扫描后为 5 首；中文标题、歌手、专辑、时长正确显示；两个文件夹分别统计为 4 首与 1 首。 |
| MP3 与 FLAC 至少各一首完整播放 | 通过 | 10 秒 FLAC 播完自动切到 12 秒 MP3；等待后媒体会话从 MP3（active item 2）切到下一首，说明两者均播放至结尾。长 MP3 也完成了后台、息屏与通知测试。 |
| 播放 / 暂停 / 上一首 / 下一首 | 通过 | 暂停时记录到 position=1144ms；点击播放后推进到 8920ms，再暂停；下一首依次切到 MP3、第三首，上一首返回 MP3。通知栏与媒体键同样生效。 |
| 拖动进度 | 通过 | 暂停在 1909ms 时拖动 SeekBar，媒体会话 position 变为 6833ms，界面时间同步显示 00:06。 |
| 播放队列 | 通过 | 队列页显示“队列中共 4 首”/“5 首”及当前项高亮；点击第 3 首后 active item 变为 2、标题变为“第三首 · 队列测试”，开始播放并返回播放页仍保持该曲。 |
| 随机播放 | 通过 | 修复了 Media3 默认随机顺序可能让“下一首”立即变灰的问题。最终实现由应用重排队列：开启时当前歌曲固定第一、其余随机；实测连续“下一首”遍历了 5 首不重复曲目后到达队尾，当前歌曲与播放位置保持；关闭随机后恢复原始顺序，当前曲目定位回原队列位置。 |
| 列表循环 / 单曲循环 | 通过 | 顺序模式下，最后一首播完回绕到第 1 首（active item 4→0）；单曲循环下，FLAC 从 6833ms 播放超过整首时长后仍为 active item 1、position=5951ms 且继续播放。按钮描述与模式文字同步更新。 |
| 后台播放与息屏播放 | 通过 | 按 Home 回到系统桌面后，MediaSession 仍为 PLAYING 且 position 持续前进，`PlaybackService` 为前台服务（foregroundId=1001）；熄屏后 `mWakefulness=Asleep`、`mWakeLockSummary=0x1`（PARTIAL_WAKE_LOCK），位置从 14852ms 推进到 20863ms。唤醒解锁后继续播放。 |
| 通知栏媒体控制 | 通过 | 通知渠道 `monotone_playback`（播放控制），标题 `05_long_background`、文本 `SoundHelix`，包含上一首、暂停/播放、下一首三个动作。实际点击通知的播放、暂停、下一首按钮均改变播放器状态；点击通知主体可打开单色播放页。 |
| 线控 / 媒体按键 | 通过（模拟按键） | 通过 `input keyevent` 验证 HEADSETHOOK(79)、MEDIA_PLAY_PAUSE(85)、MEDIA_NEXT(87)、MEDIA_PREVIOUS(88)，播放、暂停、切歌均生效。未使用真实有线耳机按键实体。 |
| 音频焦点 | 部分通过 | `dumpsys audio` 显示单色持有 GAIN 的媒体音频焦点（USAGE_MEDIA / CONTENT_TYPE_MUSIC）。启动系统音乐 `com.android.music` 播放后，单色自动暂停（state=2，position=20499ms），焦点栈顶为系统音乐；停止系统音乐后，从通知栏手动恢复成功并重新取得焦点。**未模拟真实来电或通话中断**。 |
| 耳机拔出（becoming noisy） | 未实测 | 已启用 ExoPlayer `setHandleAudioBecomingNoisy(true)`，但 adb shell 无权限发送受保护的 `android.media.AUDIO_BECOMING_NOISY` 广播（SecurityException），也未实际拔出有线耳机。建议发布前人工插拔耳机确认自动暂停。 |
| 字体、触控与无彩色回归 | 通过 | 576×1440 下截图主色仅为 `#080B0E` 背景、`#E3ECF7` 主前景、`#A9B8C8` 次要文字（另含系统状态栏白色）；首页行高约 64dp，播放按钮 56dp 高、其他按钮与标签至少 48dp；未使用渐变、阴影、彩色强调或卡片。截图见 [播放页](images/qin2-player.png)。 |
| 最终 APK 不申请 INTERNET | 通过 | `aapt2 dump badging` 列出的权限为 READ_EXTERNAL_STORAGE（maxSdk 32）、READ_MEDIA_AUDIO、POST_NOTIFICATIONS、FOREGROUND_SERVICE、FOREGROUND_SERVICE_MEDIA_PLAYBACK、WAKE_LOCK，以及 AndroidX 自动添加的本地动态接收器签名权限；无 `INTERNET`、无 `ACCESS_NETWORK_STATE`。CI 与发布工作流也会再次检查。 |
| 空库、权限与错误反馈 | 通过 | 删除测试音频并刷新 MediaStore 后，MediaStore 查询为空，音乐页显示“没有找到 MP3 或 FLAC 文件…”，设置页摘要更新为 0 首；首次进入音乐时 Android 9 运行时权限弹窗正常，拒绝/永久拒绝分支提供授权或打开应用设置入口。 |
| 版本分支与兼容范围 | 代码已实现，仅 Qin2 实测 | Android 13+ 的 READ_MEDIA_AUDIO、POST_NOTIFICATIONS 与通知权限请求路径已实现；当前没有 Android 13+ 真机，未执行该路径。v0.1 只承诺 Qin2 验收结果。 |
| 许可证与发布资料 | 部分完成 | 根目录有 GPLv3 全文、README、CHANGELOG、隐私说明、许可页和发布工作流；**尚未生成发布密钥、配置 Secrets、打标签或发布 Release**。签名步骤见 [发布签名指南](release-signing.md)。 |

## 结论与待办

Qin2 上 v0.1 的首页、占位页、本地扫描、MP3 / FLAC 播放、后台播放、通知控制、队列、循环、随机、拖动进度、桌面角色切换与主要权限行为已通过验证。

公开发布前仍需：

1. 由仓库所有者按 [发布签名指南](release-signing.md) 生成专用密钥、配置四个 Actions Secrets，并推送 `v0.1.0` 标签触发签名发布；
2. 建议人工补测真实来电 / 通话后的焦点恢复、实体有线耳机拔出自动暂停；这些没有用伪造数据冒充通过；
3. Android 13+ 的运行时通知权限和媒体权限路径需要在相应系统设备上另行验证（不属于 v0.1 的 Qin2 承诺范围）。
