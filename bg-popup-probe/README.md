# 后台弹窗探针 APK

Kotlin 真机探测工具：检测并试拉起通知 / 悬浮窗 / 厂商后台弹出 / 锁屏显示 / 全屏 Intent / 精确闹钟 / 画中画 / 动态壁纸 / QS Tile 等，用于对照各 ROM/Android 版本是否仍支持。

## 构建

```bash
export ANDROID_HOME=$HOME/android-sdk
cd bg-popup-probe
chmod +x gradlew
./gradlew :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

## 真机怎么测

1. 安装后打开「后台弹窗探针」，先看列表状态（允许/拒绝/未知）。
2. **5秒后试拉起**：按下后立刻 Home，看是否弹出「后台拉起成功」。
3. 分别测：发通知、全屏 Intent（可灭屏）、悬浮窗、20秒闹钟、画中画、设壁纸。
4. 厂商机去开：后台弹出界面、锁屏显示、自启动/后台活动、忽略电池优化。
5. 「导出报告」分享文本，便于记录机型差异。

## 说明

- 本包仅供工程验证，勿上架滥用后台弹窗。
- OPPO 后台弹出无稳定公开检测，以试拉起结果为准。
- 壁纸引擎会尝试 startActivity，多数新系统预期失败。
