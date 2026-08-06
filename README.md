# .cursor

## 后台弹窗探针

见 [`bg-popup-probe/`](bg-popup-probe/)：Kotlin 真机探测 APK，用于测试各 Android/厂商 ROM 上后台拉起、通知、悬浮窗、壁纸、画中画等路径是否仍可用。

构建：

```bash
cd bg-popup-probe && ./gradlew :app:assembleDebug
```

Debug APK：`bg-popup-probe/app/build/outputs/apk/debug/app-debug.apk`
