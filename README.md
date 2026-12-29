# HyperCanvas

把 Nugget 的 `.tendies` 壁纸带到 Android。导入一次，图层就能在息屏、锁屏和桌面之间连续移动。壁纸在设备上解析和绘制，无需联网。

<p align="center">
  <a href="https://github.com/chris477966/HyperCanvas/blob/main/docs/media/emoji-demo.mp4"><img src="docs/media/emoji-preview.gif" width="240" alt="REDMI K90 实机演示，Emoji 从桌面两侧聚拢到黄色息屏，亮屏后解锁回到两侧"></a>
</p>

<p align="center">
  <b>桌面 → 全屏 AOD → 锁屏 → 桌面</b><br>
  REDMI K90 · HyperOS 4 · Emoji<br>
  <a href="https://github.com/chris477966/HyperCanvas/blob/main/docs/media/emoji-demo.mp4">查看原始录屏（MP4 · 6.6 秒）</a>
</p>

## HyperCanvas 1.0

[下载正式版 APK](https://github.com/chris477966/HyperCanvas/releases/tag/v1.0.0) · Android 10 及以上

**升级前请备份原始壁纸包。** 1.0 启用新的正式签名。安装过 0.3.1 或同包名调试版的用户需要先卸载旧版，再安装并重新导入壁纸。卸载会清除应用数据。

首次启动可用「蓝调」示例体验息屏、锁屏和桌面三种构图。轻点或滑动预览切换状态，点「演示」自动轮播。新版适配挖孔屏、全面屏手势与三键导航。

## 全屏息屏与 LSPosed（实验性）

基于 0.3.1，主 APK 包含 AOD Bridge。普通壁纸功能无需启用模块。全屏息屏仍依赖兼容的 HyperOS、设备全屏息屏支持及可用的 LSPosed 环境。上方演示来自之前的独立模块环境。

1. 已安装独立 HyperCanvas AOD Bridge 的用户先在 LSPosed 中停用旧模块，避免重复加载。保留设备原有的全屏息屏支持配置。
2. 安装新版 HyperCanvas，在 LSPosed 中启用 HyperCanvas，仅勾选「系统界面」（com.android.systemui），重启手机。
3. 使用默认锁屏主题，把 HyperCanvas 应用到锁屏与桌面，在系统设置中开启全屏息屏。若系统界面异常，停用内置模块并重启。

内置模块仅在 Android 14 及以上尝试适配。Sleep 由主应用原生处理。构建默认从 api.xposed.info 获取 API 82 编译桩，也可设置 XPOSED_API_JAR 使用本地文件。可运行 `sh tests/check-aod-apk.sh app/build/outputs/apk/debug/app-debug.apk` 检查打包结果。

## 动画与启动

- **三态转场**　带有 Sleep 状态的壁纸从桌面或锁屏进入息屏时，用约 540 ms 过渡到同一构图，随后停止主动连续绘制。唤醒时从当前姿态继续。
- **首次解锁**　在应用中选择「首次解锁前显示当前壁纸」后，应用将当前壁纸包复制到设备加密存储，重启后输入密码前即可显示。首次解锁时复用已加载的纹理和场景。导入新包会清除旧副本，需要重新开启。
- **Emoji 背景**　对带有 `final="false"` 的临时黑色赋值保留原底色，由系统压暗。明确指定的最终黑色仍保留。这是针对实测样本的兼容处理。

演示仅展示运行效果，仓库不附带 Emoji 壁纸包。

## 使用

1. 安装正式版 APK。导入前请自行保存原始 .tendies 文件。只使用可信来源的包。
2. 点「导入 .tendies」。**导入成功会替换唯一的当前副本**。如果已经把 HyperCanvas 设为壁纸，下次壁纸重新可见时可能直接切换到新包。
3. 点「应用壁纸」，按系统提示选择锁屏和桌面。已应用 HyperCanvas 时可直接更新。若系统预览无法打开，可从动态壁纸列表选择 HyperCanvas。
4. 想恢复旧画面时重新导入旧包。蓝紫测试包和行星测试包可通过 python3 tests/demo.py 生成。

## 兼容范围

- 仅读取 ZIP 内 main.caml 及对应图片。按父路径分组，采用首个有可识别动画与图片的场景组，按 Background、Floating（及其他）、Foreground 顺序合成。支持嵌套图层、zPosition、锚点、边界裁切和相对资源路径。
- 支持部分 CAKeyframeAnimation 和 CABasicAnimation。解析图片序列、标量位移、关键帧 CGPoint 位移、旋转、缩放、透明度、显隐和尺寸。支持 keyTimes、时长、速度、延迟、偏移、循环、反向，以及近似缓动。未实现完整 Core Animation 语义。
- 系统壁纸优先使用硬件 Canvas，单渲染实例按应用堆上限使用 24 或 40 MiB 纹理缓存。导入检查使用 360×756 的首帧，系统壁纸按屏幕居中裁切。系统壁纸按屏幕刷新信号绘制，连续动画目标最高 120 fps，Android 11 及以上在硬件绘制时向系统请求 120 Hz，隐藏时撤销请求，实际帧率取决于系统调度和功耗限制，应用内预览通常为 33 ms 一帧，简单序列按帧间隔降频。离开前台或壁纸不可见时暂停。
- 支持等距色标的线性渐变，以及 Locked / Unlock 数值姿态的位置、大小、透明度插值。默认使用 Keyguard 状态，系统预览每 8 秒演示一次。实际壁纸忽略旧版循环选项。带有 Sleep 状态时进入息屏构图，亮屏可见时检查 Keyguard，从当前姿态平滑过渡。若壁纸引擎或绘制表面被系统销毁，重建时直接采用当前状态。请同时应用到锁屏与桌面。支持目标为 Locked 或 Unlock 的透明度 CASpringAnimation，按质量、阻尼、刚度近似计算，进度限制在 0–1。仅处理初速度为零、时长不超过 1.2 秒的弹簧，不处理延迟与速度修饰。其他属性沿用 900 ms 平滑插值。忽略脚本、复杂矩阵、粒子、滤镜及系统私有组件。未接管 AOD。识别出轨道并不保证视觉还原，部分不支持的资源会被跳过，损坏的后续帧可能中断播放。
- 包大小上限 128 MiB，单张编码图片 64 MiB，长边最多 8192 像素，流式读取并按约 300 万像素预算降采样（堆上限至少 256 MiB 时为 600 万），最多 6000 个 ZIP 条目，每组最多 512 个图层。导入只渲染首帧做初筛。

## 构建及测试

JDK 17、Android SDK 35、Gradle 8.7。设置 ANDROID_HOME 后在根目录执行。

```sh
sh tests/test.sh
python3 tests/inspect_tendies.py orbit.tendies
# 仅在一次性模拟器运行，可在末尾追加本地合法取得的 .tendies 路径
ANDROID_SERIAL=emulator-5584 sh tests/android.sh demo.tendies orbit.tendies
./gradlew assembleDebug
```

tests/android.sh 使用独立的 .testbed 包和 instrumentation，遍历其私有 files 目录下所有样本。复测前清理模拟器测试应用以免混入上轮文件。普通包不包含测试入口。RenderBench 解码所选资源并将 5 个时间点的画面分别与首帧比较，changed 是像素有变化的次数。测试不对画面内容打分。

格式参考 [Nugget](https://github.com/leminlimez/Nugget) 和 [社区样本库](https://github.com/SerStars/Nugget-Wallpapers)。
