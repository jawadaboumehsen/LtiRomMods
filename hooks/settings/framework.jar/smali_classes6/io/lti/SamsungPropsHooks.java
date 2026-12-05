package io.lti;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.Log;
import java.lang.reflect.Field;

public final class SamsungPropsHooks {
    private static final String TAG = "SamsungPropsHooks";
    private static final boolean DEBUG = false;

    private static final String AR_EMOJI_PACKAGE_NAME = "com.samsung.android.aremoji";
    private static final String CAMERAX_PACKAGE_NAME = "com.samsung.android.cameraxservice";
    private static final String CAMERA_PACKAGE_NAME = "com.sec.android.app.camera";
    private static final String EXPERT_RAW_PACKAGE_NAME = "com.samsung.android.app.galaxyraw";
    private static final String FM_RADIO_PACKAGE_NAME = "com.sec.android.app.fm";
    private static final String GOOD_LOCK_PACKAGE_NAME = "com.samsung.android.goodlock";
    private static final String GPHOTOS_PACKAGE_NAME = "com.google.android.apps.photos";
    private static final String SINGLE_TAKE_PACKAGE_NAME = "com.samsung.android.singletake.service";
    private static final String SMART_VIEW_PACKAGE_NAME = "com.samsung.android.smartmirroring";

    private static volatile boolean sIsUserApp;
    private static volatile String sPackageName;
    private static volatile boolean sSpoofModelProp;

    private SamsungPropsHooks() {
    }

    private static void dlog(String msg) {
        if (DEBUG) {
            Log.d(TAG, msg);
        }
    }

    private static boolean getBoolProp(String primary, String fallback, boolean defaultValue) {
        String value = SystemProperties.get(primary, "");
        if (!value.isEmpty()) {
            return SystemProperties.getBoolean(primary, defaultValue);
        }
        return SystemProperties.getBoolean(fallback, defaultValue);
    }

    private static String getRealModel() {
        String odmModel = SystemProperties.get("ro.product.odm.model", "");
        return SystemProperties.get("ro.boot.em.model", odmModel);
    }

    private static int getVersionIntField(String name, int defaultValue) {
        try {
            Field field = Build.VERSION.class.getDeclaredField(name);
            return field.getInt(null);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public static void init(Context context) {
        if (context == null) {
            return;
        }
        String packageName = context.getPackageName();
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        sPackageName = packageName;
        try {
            ApplicationInfo appInfo = context.getPackageManager().getApplicationInfo(packageName, 0);
            sIsUserApp = (appInfo.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) == 0;
        } catch (Exception e) {
            dlog("sIsUserApp = false; " + e.getClass().getName());
            sIsUserApp = false;
        }

        if (AR_EMOJI_PACKAGE_NAME.equals(packageName)
                || CAMERA_PACKAGE_NAME.equals(packageName)
                || CAMERAX_PACKAGE_NAME.equals(packageName)
                || EXPERT_RAW_PACKAGE_NAME.equals(packageName)) {
            setBuildField("MODEL", getRealModel());
            if (getVersionIntField("SEM_FIRST_SDK_INT", 35) < 35) {
                setVersionField("SEM_FIRST_SDK_INT", 35);
            }
        } else if (FM_RADIO_PACKAGE_NAME.equals(packageName)) {
            if (getVersionIntField("SEM_FIRST_SDK_INT", 31) < 31) {
                setVersionField("SEM_FIRST_SDK_INT", 31);
            }
        } else if (GOOD_LOCK_PACKAGE_NAME.equals(packageName)) {
            setBuildField("MODEL", "SM-S938B");
        } else if (GPHOTOS_PACKAGE_NAME.equals(packageName)) {
            if (getBoolProp("persist.sys.lti.gphotos", "persist.sys.unica.gphotos", true)) {
                setBuildField("BRAND", "google");
                setBuildField("MANUFACTURER", "Google");
                setBuildField("DEVICE", "marlin");
                setBuildField("PRODUCT", "marlin");
                setBuildField("MODEL", "Pixel XL");
                setBuildField("FINGERPRINT", "google/marlin/marlin:10/QP1A.191005.007.A3/5972272:user/release-keys");
            }
        } else if (SMART_VIEW_PACKAGE_NAME.equals(packageName)) {
            setBuildField("TYPE", "userdebug");
        } else if (SINGLE_TAKE_PACKAGE_NAME.equals(packageName)) {
            sSpoofModelProp = true;
        } else if (Build.MODEL.startsWith("SM-S901")
                && sIsUserApp
                && !packageName.startsWith("com.sec")
                && !packageName.startsWith("com.samsung")) {
            setBuildField("MODEL", getRealModel());
        }
    }

    public static String onSystemPropertiesGet(String key) {
        String value = ("ro.product.model".equals(key) && sSpoofModelProp) ? getRealModel() : null;
        if (value != null) {
            dlog("Spoofing \"" + key + "\" prop to \"" + value + "\"");
        }
        return value;
    }

    private static void setBuildField(String name, Object value) {
        dlog("Spoofing Build." + name + " to \"" + value + "\"");
        try {
            Field field = Build.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(null, value);
            field.setAccessible(false);
        } catch (Exception e) {
            Log.e(TAG, "Failed to spoof Build." + name, e);
        }
    }

    private static void setVersionField(String name, Object value) {
        dlog("Spoofing Build.VERSION." + name + " to \"" + value + "\"");
        try {
            Field field = Build.VERSION.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(null, value);
            field.setAccessible(false);
        } catch (Exception e) {
            Log.e(TAG, "Failed to spoof Build.VERSION." + name, e);
        }
    }
}
