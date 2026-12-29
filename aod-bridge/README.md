> 从 0.3.2-aod 起主应用内置共享的 SystemUI 入口。以下独立构建仅供旧版使用，请勿同时启用两个模块。

# HyperCanvas AOD Bridge 0.2.1-test

HyperOS 4 / REDMI K90 实验模块。与主应用分开构建和安装。当前主应用 0.2.14 已原生处理 Sleep，只需要 Bridge 的系统界面作用域。下文 0.2.12 testbed（versionCode 16）为旧版样本。未包含 APK、用户壁纸、密钥、设备日志或 OEM 代码。

## 构建

使用 JDK 17 或 21、Android SDK 35 和 Xposed API 82 编译桩。设置 XPOSED_API_JAR 为本地 jar 的绝对路径。测试时使用了 SuperWallpaper-Revived v1.5.0 源码树中的 module/libs/xposed-api-82.jar。它仅用于编译。

```sh
./gradlew -PaodBridge :aod-bridge:assembleDebug
```

## 范围与实测

- 保留 SuperWallpaper Revived 的设备全屏支持。0.2.12 旧版使用系统界面和 HyperCanvas testbed 两个作用域。系统界面部分只针对默认锁屏主题下的 HyperCanvas Live，未改变其他服务的组件身份。若系统界面异常，停用本模块并重启。
- 0.1.0 重新应用后实测支持由 0 变为 1，禁用原因从 4 变为 0。全屏样式仍由用户选择。
- 0.2.0 给 0.2.12 测试包加入 540 ms 图层转场，避免等待约 6 秒的 Display DOZE。两次桌面熄屏分别绘制 31、30 帧，达到 Sleep=1。渲染完成不保证屏幕可见。未替换图层为截图。
- 0.2.1 首次解锁后有限重试资格检查。重启实测 support=1、reason=0、on=0，支持已恢复，显示开关未恢复。尚未证明重启后全流程成功。
- 系统日志确认原测试包缺少 Direct Boot 能力，首次解锁前回退至备用壁纸。需在主应用同时处理服务声明和设备加密存储。保护私人壁纸，只对明确选择的当前场景开放。
- 不同 ROM 的内部类或字段可能变化。0.2.12 适配器仅匹配测试包 versionCode 16、targetSdk 35。新主应用应原生处理 Sleep，避免双重绘制。
