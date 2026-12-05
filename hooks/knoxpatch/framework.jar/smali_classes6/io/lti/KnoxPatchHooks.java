package io.lti;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.text.TextUtils;
import android.util.Log;

public final class KnoxPatchHooks {
    private static final String TAG = "KnoxPatchHooks";
    private static final boolean DEBUG = false;
    private static final String FIND_MY_MOBILE_PACKAGE_NAME = "com.samsung.android.fmm";
    private static final String SAMSUNG_CLOUD_PLATFORM_MANAGER_PACKAGE_NAME = "com.samsung.android.scpm";
    private static final String SAMSUNG_HEALTH_PACKAGE_NAME = "com.sec.android.app.shealth";
    private static final String SAMSUNG_TV_PLUS_PACKAGE_NAME = "com.samsung.android.tvplus";

    private static volatile String sPackageName;
    private static volatile boolean sSpoofBuildTypeProp;
    private static volatile boolean sSpoofKeystoreProp;
    private static volatile boolean sSpoofKnox;

    private KnoxPatchHooks() {
    }

    private static void dlog(String msg) {
        if (DEBUG) {
            Log.d(TAG, msg);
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
            sSpoofKnox = (appInfo.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) == 0;
        } catch (Exception e) {
            dlog("sSpoofKnox = false; " + e.getClass().getName());
            sSpoofKnox = false;
        }
        sSpoofBuildTypeProp = SAMSUNG_CLOUD_PLATFORM_MANAGER_PACKAGE_NAME.equals(packageName);
        sSpoofKeystoreProp = FIND_MY_MOBILE_PACKAGE_NAME.equals(packageName)
                || SAMSUNG_HEALTH_PACKAGE_NAME.equals(packageName)
                || SAMSUNG_TV_PLUS_PACKAGE_NAME.equals(packageName);
    }

    public static int onEDMGetAPILevel() {
        if (!sSpoofKnox) {
            return 39;
        }
        dlog("Spoofing EnterpriseDeviceManager.getAPILevel()");
        return -1;
    }

    public static String onSystemPropertiesGet(String key) {
        String value = null;
        if ("ro.build.type".equals(key)) {
            if (sSpoofBuildTypeProp) {
                value = "eng";
            }
        } else if ("ro.security.keystore.keytype".equals(key)) {
            if (sSpoofKeystoreProp) {
                value = "";
            }
        }
        if (value != null) {
            dlog("Spoofing \"" + key + "\" prop to \"" + value + "\"");
        }
        return value;
    }
}
