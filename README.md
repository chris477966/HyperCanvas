# HyperCanvas

Android 10+ 离线动态壁纸原型。通过系统文件选择器读取 Nugget 的 .tendies 包，无需 Root、LSPosed、联网或全盘存储权限。项目独立实现，未包含第三方壁纸。

## 试用

安装 Debug APK，点「导入 .tendies」，选择文件。检查应用内循环动画和时长后点「打开系统动态壁纸列表」，再选 HyperCanvas 预览。系统决定可用的桌面和锁屏选项。仅保留一个当前包，成功导入会替换本地副本。已启用的壁纸在重新可见时可能切换到新包。请只打开来源可信的文件。

## 0.1 范围

读取 main.caml 中 CAKeyframeAnimation 的 contents 图片序列，按 XML 顺序和 duration 等间隔循环，选帧数最多的一条，居中裁切填屏，目标上限约 30 fps。0.1.1 起应用在前台循环预览，离开页面暂停解码。没有执行脚本或解压到共享目录。文件上限 128 MiB，每帧压缩数据上限 8 MiB。后续帧损坏可能停止播放。

不合成其他图层，不处理 keyTimes、滤镜、粒子、脚本、Apple 系统组件及三态。未实测小米机型。后续先实现图层变换和状态时间轴，再验证 HyperOS 系统联动。

## 构建与验证

JDK 17、Android SDK 35、Gradle 8.7。设置 ANDROID_HOME 后在根目录执行。

```sh
./gradlew assembleDebug
python3 tests/demo.py
javac -encoding UTF-8 -d app/build/check app/src/main/java/io/github/chris477966/hypercanvas/Scene.java tests/Check.java
java -cp app/build/check io.github.chris477966.hypercanvas.Check demo.tendies
python3 tests/inspect_tendies.py demo.tendies
```

demo.tendies 是两色循环测试包。桌面 JVM 回归测试读取 24 个社区样本，5 个能抽取至少一条图片序列并解码所选序列，19 个未找到符合条件的序列。此结果不代表画面完整还原。格式参考 [Nugget](https://github.com/leminlimez/Nugget) 和 [社区样本库](https://github.com/SerStars/Nugget-Wallpapers)。
