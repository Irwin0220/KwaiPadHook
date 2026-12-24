# KwaiPadHook

LSPosed 模块：让**快手 App** 把手机识别为**平板**（isPad = true），以便出现平板/扫码登录入口。

## 原理（快手 14.11.30.51813 反编译）

包里 `com.yxcorp.gifshow.growth.pad` 负责平板识别：

- `PadRecognizeUtil#d()`：真实识别 —— 系统 API（`s.a()`）/ 设备型号 (`f.b()`) / 厂商正则 (`l.e()`)
- `PadPluginImpl`（dex 名 `...pad.y`）：
  - `p()` → isPad
  - `H21()` → 平板适配
  - `O41()` → 平板键盘适配

模块 hook 了这几个方法，直接返回 true（并在 `PadRecognizeUtil#d()` 兜底返回平板识别结果）。

## 安装

1. 下载 Actions 产出的 `kwpad-xposed-debug.apk` 安装
2. LSPosed 里启用 → 作用域勾选 **快手**（`com.smile.gifmaker`）
3. 强行停止快手后重新打开

## 验证

`logcat | grep -E "KwPad|PadRecognize"` 能看到 hook 日志和 `PadRecognizeUtil realRecognize()`。

如果 isPad 已经是 true 但界面没变，可再让屏幕表现为平板（sw≥600dp）：

```bash
adb shell wm size 1280x800
adb shell wm density 160
# 还原
adb shell wm size reset; adb shell wm density reset
```
