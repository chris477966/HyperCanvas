# HyperCanvas 0.2.2

Android 10+ 离线动态壁纸原型。通过文件选择器导入 Nugget 的 .tendies 文件，无需 Root、LSPosed、联网或全盘存储权限。仓库只提供原创几何测试图生成代码。

## 使用

1. 安装普通 Debug 包。导入前请自行保存原始 .tendies 文件。只使用可信来源的包。
2. 点「导入 .tendies」。**导入成功会替换唯一的当前副本**。如果已经把 HyperCanvas 设为壁纸，下次壁纸重新可见时可能直接切换到新包。
3. 应用内预览会循环显示画面。点「打开系统动态壁纸列表」，选择 HyperCanvas，再由系统确认使用范围。HyperOS 4 的直接预览入口可能立即关闭，列表入口在测试机上可用。
4. 想恢复旧画面时重新导入旧包。蓝紫测试包和行星测试包可通过 python3 tests/demo.py 生成。

## 兼容范围

- 仅读取 ZIP 内 main.caml 及对应图片。按父路径分组，采用首个有可识别动画与图片的场景组，按 Background、Floating（及其他）、Foreground 顺序合成。支持嵌套图层、zPosition、锚点、边界裁切和相对资源路径。
- 支持部分 CAKeyframeAnimation 和 CABasicAnimation。解析图片序列、标量位移、关键帧 CGPoint 位移、旋转、缩放、透明度、显隐和尺寸。支持 keyTimes、时长、速度、延迟、偏移、循环、反向，以及近似缓动。未实现完整 Core Animation 语义。
- Canvas 软件绘制，单渲染实例使用 24 MiB 纹理缓存。预览为 360×756，系统壁纸按屏幕居中裁切。帧间隔通常为 33 ms，简单序列按帧间隔降频。离开前台或壁纸不可见时暂停。
- 支持等距色标的线性渐变，以及 Locked / Unlock 数值姿态的位置、大小、透明度插值。默认使用 Keyguard 状态，应用和系统预览每 8 秒演示一次。可勾选在实际壁纸上也循环演示，选项对支持的壁纸全局生效。使用 900 ms 平滑插值，未复现原生弹簧曲线。忽略脚本、复杂矩阵、粒子、滤镜及系统私有组件。未接管 AOD。识别出轨道并不保证视觉还原，部分不支持的资源会被跳过，损坏的后续帧可能中断播放。
- 包大小上限 128 MiB，单张编码图片 64 MiB，长边最多 8192 像素，流式读取并按约 300 万像素预算降采样，最多 6000 个 ZIP 条目，每组最多 512 个图层。导入只渲染首帧做初筛。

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
