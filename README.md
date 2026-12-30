# HyperCanvas

HyperCanvas 是一款 Android 动态壁纸应用。你可以让同一张壁纸在锁屏和桌面呈现不同的画面。解锁时，画面中的元素会随着动画移动，为桌面图标留出空间。具体效果取决于壁纸的设计。

> [!WARNING]
> **v1.0.0 用户无法覆盖升级。** v1.1.1 沿用 v1.1.0 和 v0.3.1 的发布密钥，与 v1.0.0 签名不同。卸载会清除应用数据。请先确认手机或其他设备上已保留原始 .tendies 文件，再卸载 v1.0.0、安装新版、重新导入并应用壁纸。使用 LSPosed 的用户请重新检查模块启用状态与作用域。

**[下载 HyperCanvas 安卓安装包（APK）](https://github.com/chris477966/HyperCanvas/releases/download/v1.1.1/HyperCanvas-1.1.1-release.apk)**　·　[查看发布页](https://github.com/chris477966/HyperCanvas/releases/latest)

支持 Android 10 及以上。使用锁屏和桌面动态壁纸无需获取手机的 Root 权限。壁纸在手机上处理，导入后可离线使用。

<p align="center">
  <a href="https://github.com/chris477966/HyperCanvas/blob/main/docs/media/emoji-demo.mp4"><img src="docs/media/emoji-preview.gif" width="240" alt="REDMI K90 实机演示，Emoji 从桌面两侧聚拢到黄色息屏，亮屏后解锁回到两侧"></a>
</p>

<p align="center">
  <b>桌面 → 全屏息屏 → 锁屏 → 桌面</b><br>
  REDMI K90 · HyperOS 4 · Emoji<br>
  <a href="https://github.com/chris477966/HyperCanvas/blob/main/docs/media/emoji-demo.mp4">观看完整演示（MP4 · 6.6 秒）</a>
</p>

[查看 1.1.0 开发记录与验证范围](docs/1.1.0.md)

## 第一次使用

1. **安装并预览。** 在手机上下载安装包，打开文件并按系统提示安装。启动 HyperCanvas 后，打开「蓝调」示例，轻点或滑动预览画面，查看息屏、锁屏和桌面效果。也可以点「演示」自动播放。
2. **选择壁纸。** 准备一个文件名以 `.tendies` 结尾的动态壁纸包。点击「添加新墙纸」，在手机的文件选择器中找到并选中它。下载的文件通常在「下载」文件夹里。
3. **设为手机壁纸。** 预览满意后，点击「应用壁纸」，按系统提示选择「锁屏和桌面」。如果系统打开了动态壁纸列表，请在列表中选择 HyperCanvas。
4. **查看解锁效果。** 按电源键关闭屏幕，再点亮屏幕并解锁，观察壁纸从锁屏切换到桌面时的变化。

**还没有壁纸文件？** 可以先体验内置示例，或前往 [Nugget 社区壁纸库](https://github.com/SerStars/Nugget-Wallpapers) 查找 `.tendies` 文件。内置示例仅供预览，安装包不含演示中的 Emoji 壁纸。收藏保存在本机，卸载前请保留原文件。

## 常见问题

### 为什么关屏后看不到壁纸？

应用里的息屏预览用于展示壁纸关屏后的效果。要让手机在息屏时仍显示暗色壁纸，还需要设备支持**全屏息屏显示（AOD）**。如果手机只显示时间或屏幕完全变黑，仍可正常使用锁屏和桌面动态壁纸。

<details>
<summary>如何设置全屏息屏显示（可选实验功能）</summary>

此功能适用于支持全屏息屏的部分小米和 REDMI 手机。手机需要运行基于 Android 14 或更高版本的兼容 HyperOS，并已配置 LSPosed 系统模块管理工具。如果你没有使用 LSPosed，可以跳过此设置。

1. 在手机的主题设置中使用默认锁屏样式，并将 HyperCanvas 同时设为锁屏和桌面壁纸。
2. 打开 LSPosed，在模块列表中启用 HyperCanvas。作用范围仅选择「系统界面」，然后重启手机。
3. 打开手机「设置」，搜索「息屏」，开启息屏显示并选择全屏样式。

不同机型和系统版本的选项可能不同。如果系统界面出现异常，请在 LSPosed 中停用 HyperCanvas 模块并重启手机。

</details>

### 如何更换壁纸？

在首页横向滑动或从「我的收藏」选择壁纸，预览后点击「应用壁纸」。导入和预览不会替换当前壁纸。长按非当前壁纸可移除收藏，原文件会保留。升级后，旧版当前壁纸会自动加入收藏。界面文字和预览时钟使用系统字体。

### 为什么壁纸和演示里的效果不同？

每个壁纸包包含的动画不同。有些壁纸只有锁屏和桌面效果，有些还为息屏设计了单独的画面。部分特效在 Android 上可能无法完整显示。

### 如何让手机重启后、首次解锁前也显示壁纸？

应用壁纸后，点击右上角的设置图标，选择「首次解锁前显示当前壁纸」。开启后，手机会额外保存一份在解锁前就能读取的壁纸副本。若壁纸包含私人照片，建议保持关闭。更换壁纸后需要重新开启。

---

<details>
<summary>开发者资料 · 文件格式、兼容范围与构建测试</summary>

## 兼容范围

- 仅读取 ZIP 内 main.caml 及对应图片。按父路径分组，采用首个有可识别动画或状态且包含可绘制内容的场景组，按 Background、Floating（及其他）、Foreground 顺序合成。支持嵌套图层、zPosition、锚点、边界裁切和相对资源路径。
- 支持部分 CAKeyframeAnimation 和 CABasicAnimation。解析图片序列、标量位移、关键帧 CGPoint 位移、旋转、缩放、透明度、显隐和尺寸。支持 keyTimes、时长、速度、延迟、偏移、循环、反向，以及近似缓动。未实现完整 Core Animation 语义。
- 支持浅色和深色状态、基础粒子、圆角边框、部分混合模式与颜色反转。复制图层支持二维平移、旋转、缩放、延迟及透明度偏移，每组最多 512 个实例。支持 repeatDuration 和 repeatCount 指定的无限循环。
- 系统壁纸优先使用硬件 Canvas，静态图和序列帧分别缓存。每个渲染实例按应用堆上限的 3/8 分配缓存，最低 12 MiB，最高 104 MiB。这个预算不包含解码临时内存、正在显示的帧和 GPU 分配。导入检查使用 360×756 的首帧，系统壁纸按屏幕居中裁切。系统壁纸按屏幕刷新信号绘制，连续动画目标最高 120 fps，Android 11 及以上在硬件绘制时向系统请求 120 Hz，隐藏时撤销请求，实际帧率取决于系统调度和功耗限制，应用内预览通常为 33 ms 一帧，简单序列按帧间隔降频。离开前台或壁纸不可见时暂停。
- 支持等距色标的线性渐变，以及 Locked / Unlock 数值姿态的位置、大小、透明度插值。默认使用 Keyguard 状态，系统预览每 8 秒演示一次。带有 Sleep 状态时进入息屏构图，亮屏可见时检查 Keyguard，从当前姿态平滑过渡。若壁纸引擎或绘制表面被系统销毁，重建时直接采用当前状态。请同时应用到锁屏与桌面。支持目标为 Locked 或 Unlock 的透明度 CASpringAnimation，按质量、阻尼、刚度近似计算，进度限制在 0–1。仅处理初速度为零、时长不超过 1.2 秒的弹簧，不处理延迟与速度修饰。其他属性沿用 900 ms 平滑插值。不执行脚本，复杂矩阵及系统私有组件可能无法还原。全屏息屏兼容功能由可选模块提供。识别出轨道并不保证视觉还原，部分不支持的资源会被跳过，损坏的后续帧可能中断播放。
- 包大小上限 128 MiB，单张编码图片 64 MiB，长边最多 8192 像素，静态图片解码上限按内存设置为 300 万或 600 万像素，并按透明边缘裁剪。序列帧按并发轨道、帧率和缓存空间选择采样率，后台预读，帧未就绪时复用已显示帧，最多 6000 个 ZIP 条目，每组最多 512 个图层。导入时预载部分透明度动画图层并渲染首帧做初筛。

## 构建及测试

JDK 17、Android SDK 35、Gradle 8.7。设置 ANDROID_HOME 后在根目录执行。

```sh
sh tests/test.sh
python3 tests/inspect_tendies.py orbit.tendies
# 仅在一次性模拟器运行，可在末尾追加本地合法取得的 .tendies 路径
ANDROID_SERIAL=emulator-5584 sh tests/android.sh demo.tendies orbit.tendies
./gradlew assembleDebug
```

tests/android.sh 使用独立的 .testbed 包和 instrumentation，遍历其私有 files 目录下所有样本。复测前清理模拟器测试应用以免混入上轮文件。普通包不包含测试入口。RenderBench 对超过 100 个不同序列资源的样本执行 300 帧绘制指令录制测试，统计纹理缓存和预取情况，不测量实际屏幕呈现帧率。其他样本解码所选资源并将 5 个时间点的画面分别与首帧比较，changed 是像素有变化的次数。测试不对画面内容打分。

格式参考 [Nugget](https://github.com/leminlimez/Nugget) 和 [社区样本库](https://github.com/SerStars/Nugget-Wallpapers)。

构建时默认从 api.xposed.info 获取 API 82 编译桩，也可设置 `XPOSED_API_JAR` 使用本地文件。运行 `sh tests/check-aod-apk.sh app/build/outputs/apk/debug/app-debug.apk` 检查模块打包结果。

</details>
