package com.oplus.penedgefix;

import android.view.MotionEvent;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final String SYSTEMUI = "com.android.systemui";
    private static final String DETECTOR =
            "com.oplus.systemui.navigationbar.gesture.sidegesture.SideGestureDetector";
    private static final String OBSERVER =
            "com.oplus.systemui.navigationbar.observer.IpeSlideGestureRejectionObserver";
    private static final String COMPANION = OBSERVER + "$Companion";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!SYSTEMUI.equals(lpparam.packageName)) {
            return;
        }

        try {
            XposedHelpers.findAndHookMethod(
                    DETECTOR,
                    lpparam.classLoader,
                    "onMotionEventImpl",
                    MotionEvent.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            MotionEvent event = (MotionEvent) param.args[0];
                            if (event == null) {
                                return;
                            }
                            int toolType = event.getToolType(0);
                            if (toolType != MotionEvent.TOOL_TYPE_STYLUS
                                    && toolType != MotionEvent.TOOL_TYPE_ERASER) {
                                return;
                            }
                            try {
                                Object observer = getObserver(lpparam);
                                int oldState = XposedHelpers.getIntField(
                                        observer, "ipeSlideGestureState");
                                param.setObjectExtra("penedgefix_observer", observer);
                                param.setObjectExtra("penedgefix_old_ipe", Integer.valueOf(oldState));
                                XposedHelpers.setIntField(observer, "ipeSlideGestureState", 0);
                            } catch (Throwable t) {
                                XposedBridge.log("[PenEdgeFix] before failed");
                                XposedBridge.log(t);
                            }
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object observer = param.getObjectExtra("penedgefix_observer");
                            Object old = param.getObjectExtra("penedgefix_old_ipe");
                            if (observer == null || !(old instanceof Integer)) {
                                return;
                            }
                            try {
                                XposedHelpers.setIntField(
                                        observer, "ipeSlideGestureState", ((Integer) old).intValue());
                            } catch (Throwable t) {
                                XposedBridge.log("[PenEdgeFix] after failed");
                                XposedBridge.log(t);
                            }
                        }
                    });
            XposedBridge.log("[PenEdgeFix] hooked " + DETECTOR + "#onMotionEventImpl");
        } catch (Throwable t) {
            XposedBridge.log("[PenEdgeFix] hook failed");
            XposedBridge.log(t);
        }
    }

    private static Object getObserver(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> observerClass = XposedHelpers.findClass(OBSERVER, lpparam.classLoader);
        Object companion = XposedHelpers.getStaticObjectField(observerClass, "Companion");
        return XposedHelpers.callMethod(companion, "getInstance");
    }
}
