# HyperOS 4 全屏 AOD 真机对照

2026-12-29 · REDMI K90 · 单机实验，结论限于以下版本。目标是 Sleep、Locked、Unlock 三态连续转场，AOD 稳定后暂停主动渲染。

**当前阻塞点**　切回 HyperCanvas 后，系统将全屏 AOD 禁用原因标记为第三方壁纸服务。普通熄屏显示仍开启。模块在月球壁纸上成功，未让 HyperCanvas 获得同等能力。

## 版本边界

- 仓库基线为 0.2.8（bfddcb9）。本次只记录研究结果，不改变构建版本。
- 真机测试包为 io.github.chris477966.hypercanvas.testbed 0.2.12，手机 base.apk 与本地备份 SHA-256 一致，均为 `55109229322826f5b9b2dcb4b0a2aaa3c7c3e5a1234ab7315195071600418d15`。尚缺对应源码，不能用本提交复现该构建。继续开发前先从原开发机找回源码并比对。
- 月球 ALPHA-2.7.583-09081101-vulkan，MIUIAod DEV-2461.1.0.1-11041541。[SuperWallpaper-Revived v1.5.0](https://github.com/benbaobaoshigemi/SuperWallpaper-Revived/releases/tag/v1.5.0) 为官方未签名包经本地签名安装，持续渲染关闭，系统压暗及原生缩放保留。
- Apollo15.tendies 与测试应用 files/current.zip 在本地逐份计算 SHA-256，结果相同。未收录第三方素材、APK、签名密钥或原始设备日志。

## 同机对照

| Secure 设置或观察 | 原生月球 | 模块开启 + 月球 | 保持模块开启 + Apollo15 |
|---|---|---|---|
| doze_always_on | 1 | 1 | 1 |
| aod_category_name | super_wallpaper | super_wallpaper | Linkage |
| aod_using_super_wallpaper | 1 | 1 | 0 |
| sw_noaod_force_full_aod | 未安装 | 1 | 1 |
| full_screen_aod_support | 0 | 1 | 0 |
| full_screen_aod_on | 0 | 1 | 0 |
| full_screen_aod_disable_reason | 2 | 0 | 4 |
| 用户观察 | 普通小月球 | 压暗的大月球和飞船，唤醒略放大，解锁连续 | 全屏壁纸 AOD 失效 |

两种壁纸服务均为 mWhich=3，覆盖桌面和锁屏。切回后在 DOZE_SUSPEND 仍可列出 HyperCanvas 的 SurfaceFlinger 图层。图层存在不能证明画面可见。切回后取得状态快照，未采集这次切换的完整逐帧轨迹。

### 禁用原因的验证链

真机 MIUIAod 的 FullAodStrategyKt.getToastReason 按位检查原因。位 2 对应超级壁纸限制，位 4 对应资源 0x7f12019c，即 full_aod_not_support_reason_third_wallpaper。通过设备资源查询得到“三方壁纸服务息屏不支持与锁屏样式一致”。这说明系统区分两类限制。仍需定位写入原因位的具体进程及判定条件，不能据此断定仅更改模块作用域即可解决。

只读复查命令（资源名称及 ID 可能随 ROM 改变）：

```sh
adb shell settings get secure full_screen_aod_disable_reason
adb shell settings get secure full_screen_aod_support
adb shell settings get secure full_screen_aod_on
adb shell settings get secure sw_noaod_force_full_aod
adb shell cmd overlay lookup com.miui.aod com.miui.aod:string/full_aod_not_support_reason_third_wallpaper
adb shell dumpsys wallpaper | grep -E 'mWhich=|mWallpaperComponent'
```

## 月球事件时序

各行以该段电源或认证事件为零点，单位毫秒。原生及模块的样本分别采集。暂停时间只代表引擎日志，不能据此推算可见动画时长。

| 阶段 | 原生月球 | 模块全屏月球 |
|---|---|---|
| 桌面按键熄屏 | +65 AOD_2，+2066 暂停 | +58 ForceLock 改为 Lock，+2059 暂停 |
| 按键唤醒 | +5 wakingup，+9 Lock，+30 屏幕 ON | +21 跳过 LOCK 中重复的 ForceLock，+45 屏幕 ON |
| 锁屏认证完成 | +22 Desk，+24 Home，+323 重复 Desk | +10 Desk 和 Home，+311 重复 Desk |

- 模块样本在第一次唤醒后又经历锁屏超时熄屏和第二次唤醒。超时熄屏 +31 ms 丢弃 ForceLock，+330 ms 暂停。锁屏与熄屏复用构图；亮屏轻微放大的来源未量化。
- 原生直接指纹解锁的另一条记录中，Desk 早于 wallpaper.wakingup 40 ms。需对乱序和重复事件去重，已解锁时避免退回 Locked。
- 全屏熄屏期间记录到短暂 DOZE、AODOffset、再暂停。不能把每次 DOZE 恢复都视为亮屏。

## Nugget 还原与下一次验证

Apollo15 的 Floating 场景含 51 条状态赋值、6 条通配转场、18 个透明度弹簧条目。飞船 X 在 Sleep、Locked、Unlock 分别为 76、116、-401。不要把透明度弹簧套给位置。保留每层当前属性、关键帧相位和必要的速度，暂停后按需恢复，不使用静态截图替代场景。

1. 先定位系统产生第三方壁纸原因位的条件，区分设备能力、壁纸资格与实际合成可见性。保持现有模块配置做可逆对照。
2. 复测桌面熄屏、锁屏熄屏、按键亮屏、直接指纹解锁。同步记录 wallpaper 命令、Doze、首帧及用户观察，核实第三方服务能收到哪些事件。
3. 验收时分别检查全屏可见性和独立图层运动。月球的锁屏复用只验证前者。用 Apollo15 飞船位置及另一份 Sleep 差异明显的样本检查后者。

[后续进展与构建说明见独立 Bridge 模块](../aod-bridge/README.md)。
