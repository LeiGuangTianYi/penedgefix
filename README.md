# PenEdgeFix

一个用于 ColorOS / OPPO Pad 的 LSPosed 模块：让 OPPO Pencil（手写笔）的侧边返回手势绕过 IPE 防误触，同时保留手指的防误触行为。

## 问题

在部分 ColorOS 15 的 OPPO Pad 上，开启“手写笔防误触”（`ipe_palm_rejection=1`）后，手写笔从屏幕左右边缘侧滑无法触发返回手势；把系统返回手势灵敏度拉到最高也没有用。

根因在 OPPO SystemUI 的侧边手势实现中：

- `com.oplus.systemui.navigationbar.gesture.sidegesture.SideGestureDetector#onMotionEventImpl`
- 手写笔事件会被识别为 `TOOL_TYPE_STYLUS`，并读取 `IpeSlideGestureRejectionObserver.ipeSlideGestureState`
- 当 `ipe_palm_rejection=1` 时，`ipeSlideGestureState=1`，`forbidSlideGesture=true`，最终 `mAllowGesture=false`
- 因此手写笔的侧滑在进入手势逻辑前就被 IPE 防误触拦截了

把 `ipe_palm_rejection` 改成 `0` 可以恢复手写笔返回，但会同时关闭手指的防误触，不适合日常使用。

## 方案

模块只 Hook `SideGestureDetector#onMotionEventImpl(MotionEvent)`：

1. 仅当 `event.getToolType(0)` 为 `TOOL_TYPE_STYLUS` 或 `TOOL_TYPE_ERASER` 时介入；
2. 在该次事件处理期间，临时把 `IpeSlideGestureRejectionObserver.ipeSlideGestureState` 置为 `0`；
3. 事件处理结束后恢复原值。

手指事件（`TOOL_TYPE_FINGER`）完全不会进入上述逻辑，因此手指的 IPE 防误触不受影响。

## 适用环境

已在以下设备验证到 SystemUI 层：

- OPPO Pad（OPD2101），ColorOS 15 / Android 15
- KernelSU + LSPosed
- SystemUI 路径：`/system_ext/priv-app/SystemUI/SystemUI.apk`
- 作用域：`com.android.systemui`

其他 OPPO/一加平板或 ColorOS 版本可能使用不同的类名、字段名，需要自行检查 SystemUI；模块不能保证通用。

## 构建

需要 JDK 17、Android SDK（compileSdk 34）和 Gradle 8.5。

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
gradle -p . :app:assembleDebug
```

Windows 示例：

```powershell
$env:JAVA_HOME = "D:\apkbuild\jdk17\jdk-17.0.20+8"
$env:ANDROID_HOME = "D:\apkbuild\android-sdk"
D:\apkbuild\gradle\gradle-8.5\bin\gradle.bat -p . :app:assembleDebug --offline
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

## 安装

1. 安装 APK；
2. 在 LSPosed 中启用 `PenEdgeFix`；
3. 作用域只勾选“系统界面 / `com.android.systemui`”；
4. 重启 SystemUI 或重启平板。

包名使用 `com.penedgefix`，避免 OPPO 对 `com.oplus.*` 包名的共享 UID/签名校验。

## 验证

保持 `ipe_palm_rejection=1`，执行：

```bash
adb shell input stylus swipe 5 800 300 800 350
```

SystemUI 日志中应该看到：

```text
mAllowGesture: true ,isStylusEvent = true ,forbidSlideGesture = false
Triggered back: down=true, up=true
```

如果设备在安全锁屏上，侧滑返回本身会被系统禁用，`mAllowGesture` 仍可能为 `false`；需要解锁后再测试。

## 注意

- 本模块只处理 SystemUI 中已经到达的手写笔事件，不修改底层触摸驱动，也不会让不支持手写笔的设备获得压感。
- 不同 ROM 的 SystemUI 可能混淆类名/字段名；升级系统后如失效，需要重新检查对应类。
- 使用前请确认自己拥有设备并接受修改 SystemUI 行为的风险。
