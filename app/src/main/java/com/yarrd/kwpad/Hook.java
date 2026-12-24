package com.yarrd.kwpad;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 让快手 App 把手机识别为平板（KwaiPadHook）。
 *
 * 目标（快手 14.11.30.51813 反编译核对）：
 *   com.yxcorp.gifshow.growth.pad.PadRecognizeUtil
 *       #d()   -> RecognizeResult  真实识别入口（OS API / 设备型号 / 厂商正则）
 *   com.yxcorp.gifshow.growth.pad.s
 *       #a()   -> boolean          系统 API 识别（华为/vivo/OPPO/联想 专有接口）
 *   com.yxcorp.gifshow.growth.pad.y   （PadPluginImpl）
 *       #p()   -> boolean          isPad
 *       #H21() -> boolean          平板适配
 *       #O41() -> boolean          平板键盘适配
 */
public class Hook implements IXposedHookLoadPackage {

    private static final String TAG = "KwPad";
    private static final String PKG = "com.smile.gifmaker";
    private static final String PAD_PKG = "com.yxcorp.gifshow.growth.pad.";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!PKG.equals(lp.packageName)) return;
        final ClassLoader cl = lp.classLoader;

        XposedBridge.log(TAG + ": loaded in " + PKG + ", model=" + android.os.Build.MODEL
                + ", manufacturer=" + android.os.Build.MANUFACTURER);

        // isPad → true
        hookTrue(cl, PAD_PKG + "y", "p");
        // 平板适配 → true
        hookTrue(cl, PAD_PKG + "y", "H21");
        // 平板键盘适配 → true
        hookTrue(cl, PAD_PKG + "y", "O41");
        // 系统 API 识别 → true
        hookTrue(cl, PAD_PKG + "s", "a");

        // 兜底：底层识别入口直接返回"平板结果"
        try {
            XposedHelpers.findAndHookMethod(PAD_PKG + "PadRecognizeUtil", cl, "d",
                    new XC_MethodReplacement() {
                        @Override
                        protected Object replaceHookedMethod(MethodHookParam param) {
                            try {
                                ClassLoader c2 = param.method.getDeclaringClass().getClassLoader();
                                Class<?> src = XposedHelpers.findClass(
                                        PAD_PKG + "PadRecognizeSource", c2);
                                Object os = XposedHelpers.getStaticObjectField(src, "OS");
                                Class<?> res = XposedHelpers.findClass(
                                        PAD_PKG + "PadRecognizeUtil$RecognizeResult", c2);
                                return XposedHelpers.newInstance(res, true, os,
                                        "系统API识别", "");
                            } catch (Throwable t) {
                                XposedBridge.log(TAG + ": build RecognizeResult fail: " + t);
                                return null;
                            }
                        }
                    });
            XposedBridge.log(TAG + ": hooked PadRecognizeUtil#d");
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": hook PadRecognizeUtil#d fail: " + t);
        }
    }

    private static void hookTrue(ClassLoader cl, String cls, String method) {
        try {
            XposedHelpers.findAndHookMethod(cls, cl, method,
                    new XC_MethodReplacement() {
                        @Override
                        protected Object replaceHookedMethod(MethodHookParam param) {
                            return Boolean.TRUE;
                        }
                    });
            XposedBridge.log(TAG + ": hooked " + cls + "#" + method);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": hook " + cls + "#" + method + " fail: " + t);
        }
    }
}
