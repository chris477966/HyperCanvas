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

## 0.2.14 测试版

- **三态转场**　带有 Sleep 状态的壁纸从桌面或锁屏进入息屏时，用约 540 ms 过渡到同一构图，随后停止主动连续绘制。唤醒时从当前姿态继续。
- **首次解锁**　在应用中选择「首次解锁前显示当前壁纸」后，应用将当前壁纸包复制到设备加密存储，重启后输入密码前即可显示。首次解锁时复用已加载的纹理和场景。导入新包会清除旧副本，需要重新开启。
- **Emoji 背景**　对带有 `final="false"` 的临时黑色赋值保留原底色，由系统压暗。明确指定的最终黑色仍保留。这是针对实测样本的兼容处理。

普通动态壁纸支持 Android 10+，无需 Root 或 LSPosed。演示中的**全屏 AOD** 已在 REDMI K90 的 HyperOS 4 上验证，使用 [HyperCanvas AOD Bridge 0.2.1](aod-bridge/README.md) 和 [SuperWallpaper-Revived 1.5.0](https://github.com/benbaobaoshigemi/SuperWallpaper-Revived/releases/tag/v1.5.0)，并开启系统息屏样式「和锁屏样式一致」。其他 ROM 的支持情况待验证。[查看真机对照记录](docs/hyperos4-aod.md)

本版从 0.2.8 源码继续开发，未移植另一份 0.2.12 测试包的缩略图同步和三态预览。实测包构建命令为 `./gradlew -Ptestbed :app:assembleDebug`。签名不同的同名 APK 无法原地更新。演示仅展示运行效果，仓库不附带 Emoji 壁纸包。

## 使用

1. 安装普通 Debug 包。导入前请自行保存原始 .tendies 文件。只使用可信来源的包。
2. 点「导入 .tendies」。**导入成功会替换唯一的当前副本**。如果已经把 HyperCanvas 设为壁纸，下次壁纸重新可见时可能直接切换到新包。
3. 应用内预览会循环显示画面。点「打开系统动态壁纸列表」，选择 HyperCanvas，再由系统确认使用范围。HyperOS 4 的直接预览入口可能立即关闭，列表入口在测试机上可用。
4. 想恢复旧画面时重新导入旧包。蓝紫测试包和行星测试包可通过 python3 tests/demo.py 生成。

## 兼容范围

- 仅读取 ZIP 内 main.caml 及对应图片。按父路径分组，采用首个有可识别动画与图片的场景组，按 Background、Floating（及其他）、Foreground 顺序合成。支持嵌套图层、zPosition、锚点、边界裁切和相对资源路径。
- 支持部分 CAKeyframeAnimation 和 CABasicAnimation。解析图片序列、标量位移、关键帧 CGPoint 位移、旋转、缩放、透明度、显隐和尺寸。支持 keyTimes、时长、速度、延迟、偏移、循环、反向，以及近似缓动。未实现完整 Core Animation 语义。
- 系统壁纸优先使用硬件 Canvas，应用内预览使用软件 Canvas，单渲染实例按应用堆上限使用 24 或 40 MiB 纹理缓存。预览为 360×756，系统壁纸按屏幕居中裁切。系统壁纸按屏幕刷新信号绘制，连续动画目标最高 120 fps，Android 11 及以上在硬件绘制时向系统请求 120 Hz，隐藏时撤销请求，实际帧率取决于系统调度和功耗限制，应用内预览通常为 33 ms 一帧，简单序列按帧间隔降频。离开前台或壁纸不可见时暂停。
- 支持等距色标的线性渐变，以及 Locked / Unlock 数值姿态的位置、大小、透明度插值。默认使用 Keyguard 状态，应用和系统预览每 8 秒演示一次。实际壁纸忽略旧版循环选项。带有 Sleep 状态时进入息屏构图，亮屏可见时检查 Keyguard，从当前姿态平滑过渡。若壁纸引擎或绘制表面被系统销毁，重建时直接采用当前状态。请同时应用到锁屏与桌面。支持目标为 Locked 或 Unlock 的透明度 CASpringAnimation，按质量、阻尼、刚度近似计算，进度限制在 0–1。仅处理初速度为零、时长不超过 1.2 秒的弹簧，不处理延迟与速度修饰。其他属性沿用 900 ms 平滑插值。忽略脚本、复杂矩阵、粒子、滤镜及系统私有组件。未接管 AOD。识别出轨道并不保证视觉还原，部分不支持的资源会被跳过，损坏的后续帧可能中断播放。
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

## 0.2.0 验证记录

[Android 14 模拟器采样结果](tests/samples-0.2.0.csv) 覆盖 24 个社区包。14 个能渲染，所选图片均成功解码，其中 11 个在 173、537、1245、2517、4321 毫秒的采样中至少出现一次与首帧不同的画面。3 个未观察到变化，10 个未识别到支持的动画。文件名在传输时去掉空格。此结果未与 iOS 画面逐帧对比。HyperOS 4 真机在独立测试包中验证了原创行星场景的应用内动画，未替换现有锁屏和桌面素材。

## 导入失败恢复测试

在全新的一次性模拟器测试包上运行 tests/android.sh demo.tendies orbit.tendies large.tendies 后，可执行以下命令。此测试会在测试包中留下 current.zip，已有该文件时拒绝运行。

```sh
pkg=io.github.chris477966.hypercanvas.testbed
adb shell am instrument -w -e checkImport true "$pkg/io.github.chris477966.hypercanvas.RenderBench"
```

REDMI K90（Android 17）上若打印完三个 sample 后未进入测试页，在同一设备的另一终端执行以下命令拉起测试页。

```sh
adb shell am start -n io.github.chris477966.hypercanvas.testbed/io.github.chris477966.hypercanvas.MainActivity
```

本次模拟器与 REDMI K90 均返回 recovery=PASS。首次导入 demo 后再导入不存在的文件，验证原文件字节不变、预览任务恢复、系统壁纸入口可用。三个样本 demo、orbit、large 均解码 2/2，五次采样中分别有 2、5、2 次不同于首帧。未设置系统壁纸。

## 0.2.3 真机验证

REDMI K90（Android 17）独立测试包在 Apollo15 中识别 8 个图层、4 条动画、3 个透明度弹簧，解码 2/2。固定在 1600 ms，切回旧透明度插值时画面像素发生变化。0 与 3000 ms 的采样中，约 47% 的采样点至少一个 RGB 通道相差 20 以上。没有与原生 iOS 逐帧比对，也未替换系统壁纸。自备样本可用 `sh tests/test.sh /path/to/Apollo15.tendies` 复测。

## 0.2.5 构图校正

对包含 states 且显式声明 geometryFlipped 为 0 或 false 的根图层，尝试使用左下角原点，位图保持正向。这是依据 Apollo15 锁屏构图推断的规则，其他导出格式仍需验证。390×844 画布上的飞船锁屏中心由 (116,161) 映射到 Android 的 (116,683)。桌面继续使用包内 Unlock 位置和尺寸。REDMI K90 实测背景解码 1944×3024，未与 iOS 截图逐像素比对。

## 0.2.6 性能验证

REDMI K90 上 Apollo15 的系统壁纸使用硬件 Canvas。调试日志记录到连续两轮桌面与锁屏的双向切换，同一壁纸线程期间没有重新解码。桌面两个约 3 秒窗口的绘制速率为 60 和 59 fps。计数来自应用绘制循环，不能反映系统合成器实际显示的每一帧。当前壁纸暂时不可见时保留缓存，恢复可见时核对文件 inode，文件替换时重新加载。

## 0.2.8 状态图层

新增状态中的 transform.scale.xy、transform.rotation.z 和图层 RGB 底色。HarmonyOSEmoji 的 Unlock 状态下，6 个表情按包内 0.3 倍缩放绘制，左右各 3 个。自备同名样本可用 sh tests/test.sh /path/to/HarmonyOSEmoji.tendies 复测。Sleep 的位置、缩放、旋转、透明度与背景已可解析，尚未接入系统息屏显示。此版本不依赖息屏模块。
