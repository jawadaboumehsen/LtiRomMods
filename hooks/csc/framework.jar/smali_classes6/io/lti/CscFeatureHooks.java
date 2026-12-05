package io.lti;

import android.app.ActivityThread;
import android.text.TextUtils;
import android.util.Log;
import java.util.HashMap;

public final class CscFeatureHooks {
    private static final String TAG = "CscFeatureHooks";
    private static final boolean DEBUG = false;
    private static final String CAMERA_PACKAGE_NAME = "com.sec.android.app.camera";

    private static final HashMap<String, Boolean> BOOLEAN_FEATURES = new HashMap<>();
    private static final HashMap<String, String> STRING_FEATURES = new HashMap<>();
    private static final HashMap<String, Integer> INTEGER_FEATURES = new HashMap<>();

    static {
        BOOLEAN_FEATURES.put("CscFeature_Common_SupportPrivateMode", Boolean.TRUE);
        BOOLEAN_FEATURES.put("CscFeature_Setting_EnableHwVersionDisplay", Boolean.TRUE);
        BOOLEAN_FEATURES.put("CscFeature_Wifi_SupportBlockSkipForSetupWizard", Boolean.FALSE);
        BOOLEAN_FEATURES.put("CscFeature_Wifi_SupportNetworkConnectionsRequired", Boolean.FALSE);

        STRING_FEATURES.put("CscFeature_Common_ConfigSvcProviderForUnknownNumber", "whitepages,whitepages,off");
        STRING_FEATURES.put("CscFeature_Common_ConfigYuva", "");
        STRING_FEATURES.put("CscFeature_VoiceCall_ConfigRecording", "RecordingAllowed");
        STRING_FEATURES.put("CscFeature_SmartManager_ConfigSubFeatures", "");

        INTEGER_FEATURES.put("CscFeature_Setting_ConfigTypeHelp", 0);
    }

    private CscFeatureHooks() {
    }

    private static void dlog(String msg) {
        if (DEBUG) {
            Log.d(TAG, msg);
        }
    }

    public static Boolean onGetBoolean(String featureName) {
        Boolean value = BOOLEAN_FEATURES.get(featureName);
        if (value != null) {
            dlog("Spoofing \"" + featureName + "\" to \"" + value + "\"");
        }
        return value;
    }

    public static Integer onGetInt(String featureName) {
        Integer value = INTEGER_FEATURES.get(featureName);
        if (value != null) {
            dlog("Spoofing \"" + featureName + "\" to \"" + value + "\"");
        }
        return value;
    }

    public static String onGetString(String featureName) {
        String value = STRING_FEATURES.get(featureName);
        if (value != null) {
            dlog("Spoofing \"" + featureName + "\" to \"" + value + "\"");
        }
        return value;
    }

    public static String onGetCountryCode() {
        String packageName = ActivityThread.currentPackageName();
        String value = (!TextUtils.isEmpty(packageName) && CAMERA_PACKAGE_NAME.equals(packageName))
                ? "USA"
                : null;
        if (value != null) {
            dlog("Spoofing SemSystemProperties.getCountryCode() to \"" + value + "\"");
        }
        return value;
    }
}
