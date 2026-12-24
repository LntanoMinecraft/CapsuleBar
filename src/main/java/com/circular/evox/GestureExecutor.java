package com.circular.evox;

import android.annotation.SuppressLint;
import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.view.KeyEvent;
import android.widget.Toast;

import java.lang.reflect.Method;

/**
 * SystemUI 进程内的胶囊手势动作执行器（无 legacy Xposed 依赖）。
 */
public final class GestureExecutor {

    private static volatile boolean sTorchEnabled = false;
    private static volatile boolean sTorchCallbackRegistered = false;

    public interface TileToggleHandler {
        String toggleTile(Context context, String specOrLabel);
    }

    public static void execute(Context context, String action, String tileSpec,
                               boolean showToast, TileToggleHandler tileHandler) {
        if (context == null || action == null || GestureConfig.ACTION_NONE.equals(action)) return;
        String msg = null;
        try {
            switch (action) {
                case GestureConfig.ACTION_MOBILE_DATA:
                    msg = toggleMobileData(context);
                    break;
                case GestureConfig.ACTION_POWER_SAVE:
                    msg = togglePowerSave(context, tileHandler);
                    break;
                case GestureConfig.ACTION_WIFI:
                    msg = toggleWifi(context);
                    break;
                case GestureConfig.ACTION_BLUETOOTH:
                    msg = toggleBluetooth(context);
                    break;
                case GestureConfig.ACTION_LOCATION:
                    msg = toggleLocation(context);
                    break;
                case GestureConfig.ACTION_FLASHLIGHT:
                    msg = toggleFlashlight(context);
                    break;
                case GestureConfig.ACTION_AUTO_ROTATE:
                    msg = toggleAutoRotate(context);
                    break;
                case GestureConfig.ACTION_DND:
                    msg = toggleDnd(context);
                    break;
                case GestureConfig.ACTION_RINGER_MODE:
                    msg = cycleRingerMode(context);
                    break;
                case GestureConfig.ACTION_AIRPLANE:
                    msg = toggleAirplaneMode(context);
                    break;
                case GestureConfig.ACTION_LOCK_SCREEN:
                    msg = lockScreen(context);
                    break;
                case GestureConfig.ACTION_SCREENSHOT:
                    msg = takeScreenshot(context);
                    break;
                case GestureConfig.ACTION_MEDIA_PLAY_PAUSE:
                    msg = toggleMediaPlayPause(context);
                    break;
                case GestureConfig.ACTION_EXPAND_NOTIF:
                    expandStatusBar(context, false);
                    break;
                case GestureConfig.ACTION_EXPAND_QS:
                    expandStatusBar(context, true);
                    break;
                case GestureConfig.ACTION_QS_TILE:
                    if (tileHandler != null) {
                        msg = tileHandler.toggleTile(context, tileSpec);
                    } else {
                        msg = "快捷磁贴控制器未就绪";
                    }
                    break;
                default:
                    break;
            }
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar GestureExecutor fail action=" + action + ": " + t);
            msg = "手势执行失败";
        }

        if (showToast && msg != null && !msg.isEmpty()) {
            final String fMsg = msg;
            new Handler(Looper.getMainLooper()).post(() -> {
                try {
                    Toast.makeText(context, fMsg, Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {}
            });
        }
    }

    @SuppressLint("MissingPermission")
    private static String toggleMobileData(Context context) {
        TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        if (tm == null) return "无法访问移动网络服务";

        int subId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        try {
            subId = SubscriptionManager.getDefaultDataSubscriptionId();
            if (SubscriptionManager.isValidSubscriptionId(subId)) {
                tm = tm.createForSubscriptionId(subId);
            }
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar mobile_data subId fail: " + t);
        }

        // DATA_ENABLED_REASON_USER = 0（@SystemApi，反射调用以兼容公开 SDK 编译）
        final int reasonUser = 0;
        boolean enabled = false;
        boolean readOk = false;
        try {
            Method m = TelephonyManager.class.getMethod("isDataEnabledForReason", int.class);
            enabled = (Boolean) m.invoke(tm, reasonUser);
            readOk = true;
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar mobile_data isDataEnabledForReason fail (subId=" + subId + "): " + t);
        }
        if (!readOk) {
            try {
                enabled = (Boolean) TelephonyManager.class.getMethod("isDataEnabled").invoke(tm);
                readOk = true;
            } catch (Throwable t) {
                HookBridge.log("CapsuleBar mobile_data isDataEnabled fail (subId=" + subId + "): " + t);
            }
        }
        if (!readOk) return "无法读取移动数据状态";

        boolean target = !enabled;
        boolean ok = false;
        try {
            Method m = TelephonyManager.class.getMethod("setDataEnabledForReason", int.class, boolean.class);
            m.invoke(tm, reasonUser, target);
            ok = true;
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar mobile_data setDataEnabledForReason fail (subId=" + subId + "): " + t);
        }

        if (!ok) {
            try {
                Method m = TelephonyManager.class.getMethod("setDataEnabled", boolean.class);
                m.invoke(tm, target);
                ok = true;
            } catch (Throwable t) {
                HookBridge.log("CapsuleBar mobile_data setDataEnabled fail (subId=" + subId + "): " + t);
            }
        }
        return ok ? (target ? "移动数据已开启" : "移动数据已关闭") : "切换移动数据失败";
    }

    private static boolean isXiaomiDevice(Context context) {
        String brand = android.os.Build.BRAND != null ? android.os.Build.BRAND.toLowerCase(java.util.Locale.US) : "";
        String mfr = android.os.Build.MANUFACTURER != null ? android.os.Build.MANUFACTURER.toLowerCase(java.util.Locale.US) : "";
        if (brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco")
                || mfr.contains("xiaomi")) {
            return true;
        }
        try {
            return Settings.System.getInt(context.getContentResolver(), "POWER_SAVE_MODE_OPEN", -1) != -1;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String togglePowerSave(Context context, TileToggleHandler tileHandler) {
        // 小米 MIUI / HyperOS 使用独立省电开关（POWER_SAVE_MODE_OPEN），优先触发系统原生省电磁贴以真正切换省电模式
        if (isXiaomiDevice(context)) {
            if (tileHandler != null) {
                for (String key : new String[]{"saver", "powermode", "省电模式"}) {
                    try {
                        String res = tileHandler.toggleTile(context, key);
                        if (res != null && !res.contains("未找到") && !res.contains("失败")) {
                            return res;
                        }
                    } catch (Throwable ignored) {}
                }
            }
            try {
                int cur = Settings.System.getInt(context.getContentResolver(), "POWER_SAVE_MODE_OPEN", 0);
                boolean target = (cur != 1);
                Settings.System.putInt(context.getContentResolver(), "POWER_SAVE_MODE_OPEN", target ? 1 : 0);
                android.content.Intent miuiIntent = new android.content.Intent("miui.intent.action.POWER_SAVE_MODE_CHANGED");
                miuiIntent.putExtra("POWER_SAVE_MODE_OPEN", target);
                context.sendBroadcast(miuiIntent);
                return target ? "省电模式已开启" : "省电模式已关闭";
            } catch (Throwable t) {
                HookBridge.log("CapsuleBar miui power_save fallback fail: " + t);
            }
        }
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm == null) return "无法访问电源服务";
        boolean target = !pm.isPowerSaveMode();
        boolean ok = false;
        try {
            Method m = PowerManager.class.getMethod("setPowerSaveModeEnabled", boolean.class);
            Object r = m.invoke(pm, target);
            ok = (r instanceof Boolean) ? (Boolean) r : true;
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar power_save reflect fail: " + t);
        }
        if (!ok) {
            try {
                Settings.Global.putInt(context.getContentResolver(), "low_power", target ? 1 : 0);
                ok = true;
            } catch (Throwable ignored) {}
        }
        return ok ? (target ? "省电模式已开启" : "省电模式已关闭") : "切换省电模式失败";
    }

    @SuppressWarnings("deprecation")
    private static String toggleWifi(Context context) {
        WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wm == null) return "无法访问 Wi-Fi 服务";
        boolean target = !wm.isWifiEnabled();
        boolean ok = wm.setWifiEnabled(target);
        return ok ? (target ? "Wi-Fi 已开启" : "Wi-Fi 已关闭") : "切换 Wi-Fi 失败";
    }

    @SuppressLint("MissingPermission")
    @SuppressWarnings("deprecation")
    private static String toggleBluetooth(Context context) {
        BluetoothManager bm = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = (bm != null) ? bm.getAdapter() : BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) return "设备不支持蓝牙";
        boolean target = !adapter.isEnabled();
        boolean ok = target ? adapter.enable() : adapter.disable();
        return ok ? (target ? "蓝牙已开启" : "蓝牙已关闭") : "切换蓝牙失败";
    }


    private static String toggleLocation(Context context) {
        try {
            android.location.LocationManager lm = (android.location.LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            boolean enabled = false;
            try {
                if (lm != null) {
                    enabled = lm.isLocationEnabled();
                } else {
                    enabled = Settings.Secure.getInt(context.getContentResolver(), Settings.Secure.LOCATION_MODE, 0) != 0;
                }
            } catch (Throwable ignored) {
                try {
                    enabled = Settings.Secure.getInt(context.getContentResolver(), Settings.Secure.LOCATION_MODE, 0) != 0;
                } catch (Throwable ignored2) {}
            }
            boolean target = !enabled;
            boolean ok = false;
            if (lm != null) {
                try {
                    android.os.UserHandle uh = android.os.Process.myUserHandle();
                    Method m = android.location.LocationManager.class.getMethod("setLocationEnabledForUser", boolean.class, android.os.UserHandle.class);
                    m.invoke(lm, target, uh);
                    ok = true;
                } catch (Throwable ignored) {}
            }
            if (!ok) {
                try {
                    int mode = target ? Settings.Secure.LOCATION_MODE_HIGH_ACCURACY : Settings.Secure.LOCATION_MODE_OFF;
                    Settings.Secure.putInt(context.getContentResolver(), Settings.Secure.LOCATION_MODE, mode);
                    ok = true;
                } catch (Throwable t) {
                    HookBridge.log("CapsuleBar location fallback fail: " + t);
                }
            }
            return ok ? (target ? "定位已开启" : "定位已关闭") : "切换定位失败";
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar location fail: " + t);
            return "切换定位失败";
        }
    }

    private static String toggleFlashlight(Context context) {
        CameraManager cm = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        if (cm == null) return "无法访问相机服务";

        if (!sTorchCallbackRegistered) {
            sTorchCallbackRegistered = true;
            try {
                cm.registerTorchCallback(new CameraManager.TorchCallback() {
                    @Override
                    public void onTorchModeChanged(String cameraId, boolean enabled) {
                        sTorchEnabled = enabled;
                    }
                }, new Handler(Looper.getMainLooper()));
            } catch (Throwable ignored) {}
        }

        try {
            String backCamId = null;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                Boolean hasFlash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash)) {
                    if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                        backCamId = id;
                        break;
                    }
                    if (backCamId == null) backCamId = id;
                }
            }
            if (backCamId == null) return "未找到闪光灯";
            boolean target = !sTorchEnabled;
            cm.setTorchMode(backCamId, target);
            sTorchEnabled = target;
            return target ? "手电筒已开启" : "手电筒已关闭";
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar flashlight fail: " + t);
            return "切换手电筒失败";
        }
    }

    private static String toggleAutoRotate(Context context) {
        try {
            int cur = Settings.System.getInt(context.getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, 0);
            int target = (cur == 0) ? 1 : 0;
            Settings.System.putInt(context.getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, target);
            return (target == 1) ? "自动旋转已开启" : "自动旋转已关闭";
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar auto_rotate fail: " + t);
            return "切换自动旋转失败";
        }
    }

    private static String toggleDnd(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return "无法访问通知服务";
        try {
            int cur = nm.getCurrentInterruptionFilter();
            boolean enableDnd = (cur == NotificationManager.INTERRUPTION_FILTER_ALL
                    || cur == NotificationManager.INTERRUPTION_FILTER_UNKNOWN);
            nm.setInterruptionFilter(enableDnd
                    ? NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    : NotificationManager.INTERRUPTION_FILTER_ALL);
            return enableDnd ? "勿扰模式已开启" : "勿扰模式已关闭";
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar dnd fail: " + t);
            return "切换勿扰模式失败";
        }
    }

    private static String cycleRingerMode(Context context) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return "无法访问音频服务";
        int cur = am.getRingerMode();
        int next;
        String label;
        if (cur == AudioManager.RINGER_MODE_NORMAL) {
            next = AudioManager.RINGER_MODE_VIBRATE;
            label = "已切换为震动模式";
        } else if (cur == AudioManager.RINGER_MODE_VIBRATE) {
            next = AudioManager.RINGER_MODE_SILENT;
            label = "已切换为静音模式";
        } else {
            next = AudioManager.RINGER_MODE_NORMAL;
            label = "已切换为响铃模式";
        }
        am.setRingerMode(next);
        return label;
    }

    private static String toggleAirplaneMode(Context context) {
        boolean cur = Settings.Global.getInt(context.getContentResolver(),
                Settings.Global.AIRPLANE_MODE_ON, 0) != 0;
        boolean target = !cur;
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                Method m = ConnectivityManager.class.getMethod("setAirplaneMode", boolean.class);
                m.invoke(cm, target);
                return target ? "飞行模式已开启" : "飞行模式已关闭";
            }
        } catch (Throwable ignored) {}

        try {
            Settings.Global.putInt(context.getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON, target ? 1 : 0);
            Intent intent = new Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED);
            intent.putExtra("state", target);
            context.sendBroadcast(intent);
            return target ? "飞行模式已开启" : "飞行模式已关闭";
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar airplane fail: " + t);
            return "切换飞行模式失败";
        }
    }

    private static String lockScreen(Context context) {
        try {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                Method m = PowerManager.class.getMethod("goToSleep", long.class);
                m.invoke(pm, SystemClock.uptimeMillis());
                return null;
            }
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar lock_screen fail: " + t);
        }
        return "锁屏失败";
    }

    private static String takeScreenshot(Context context) {
        try {
            Class<?> helperCls = Class.forName("com.android.internal.util.ScreenshotHelper");
            Object helper = helperCls.getConstructor(Context.class).newInstance(context);
            Handler h = new Handler(Looper.getMainLooper());
            for (Method m : helperCls.getMethods()) {
                if (!"takeScreenshot".equals(m.getName())) continue;
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 3 && pt[0] == int.class && pt[1] == Handler.class) {
                    m.invoke(helper, 0, h, null);
                    return null;
                } else if (pt.length == 4 && pt[0] == int.class && pt[1] == int.class && pt[2] == Handler.class) {
                    m.invoke(helper, 1, 0, h, null);
                    return null;
                }
            }
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar ScreenshotHelper miss: " + t);
        }

        try {
            Class<?> imCls = Class.forName("android.hardware.input.InputManager");
            Object im = imCls.getMethod("getInstance").invoke(null);
            Method inject = imCls.getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
            long now = SystemClock.uptimeMillis();
            inject.invoke(im, new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SYSRQ, 0), 0);
            inject.invoke(im, new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SYSRQ, 0), 0);
            return null;
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar screenshot fallback fail: " + t);
        }
        return "截屏触发失败";
    }

    private static String toggleMediaPlayPause(Context context) {
        try {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                long now = SystemClock.uptimeMillis();
                KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0);
                KeyEvent up = new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0);
                am.dispatchMediaKeyEvent(down);
                am.dispatchMediaKeyEvent(up);
                return null;
            }
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar media play/pause AudioManager fail: " + t);
        }

        try {
            Class<?> imCls = Class.forName("android.hardware.input.InputManager");
            Object im = imCls.getMethod("getInstance").invoke(null);
            Method inject = imCls.getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
            long now = SystemClock.uptimeMillis();
            inject.invoke(im, new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0), 0);
            inject.invoke(im, new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0), 0);
            return null;
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar media play/pause fallback fail: " + t);
        }
        return "媒体控制触发失败";
    }

    private static void expandStatusBar(Context context, boolean quickSettings) {
        try {
            Object sb = context.getSystemService("statusbar");
            if (sb == null) return;
            Class<?> sbCls = Class.forName("android.app.StatusBarManager");
            if (quickSettings) {
                try {
                    sbCls.getMethod("expandSettingsPanel").invoke(sb);
                } catch (Throwable t) {
                    sbCls.getMethod("expandSettingsPanel", String.class).invoke(sb, (Object) null);
                }
            } else {
                sbCls.getMethod("expandNotificationsPanel").invoke(sb);
            }
        } catch (Throwable t) {
            HookBridge.log("CapsuleBar expandStatusBar fail: " + t);
        }
    }
}
