package io.lti;

import android.os.SystemProperties;
import android.util.Log;
import java.util.HashMap;

public final class FloatingFeatureHooks {
    private static final String TAG = "FloatingFeatureHooks";
    private static final boolean DEBUG = false;

    private static final int ANIMATION_HIGH_END = 0;
    private static final int ANIMATION_MASS = 1;
    private static final int ANIMATION_LOW_END = 2;
    private static final int ANIMATION_LOWEST_END = 3;

    private static final HashMap<String, Boolean> BOOLEAN_FEATURES = new HashMap<>();
    private static final HashMap<String, String> STRING_FEATURES = new HashMap<>();
    private static final HashMap<String, Integer> INTEGER_FEATURES = new HashMap<>();

    static {
        boolean blurSupported = !SystemProperties.get("ro.board.platform", "").startsWith("mt")
                && getBoolProp("persist.sys.lti.nativeblur", "persist.sys.unica.nativeblur", true);
        BOOLEAN_FEATURES.put("SEC_FLOATING_FEATURE_GRAPHICS_SUPPORT_3D_SURFACE_TRANSITION_FLAG", blurSupported);

        if (SystemProperties.get("ro.boot.em.model", "").startsWith("SM-G781")) {
            STRING_FEATURES.put("SEC_FLOATING_FEATURE_SETTINGS_CONFIG_BRAND_NAME", "Galaxy S20 FE 5G");
            STRING_FEATURES.put("SEC_FLOATING_FEATURE_SETTINGS_CONFIG_FCC_ID", "A3LSMG781B");
        }

        INTEGER_FEATURES.put("SEC_FLOATING_FEATURE_LCD_CONFIG_AOD_FULLSCREEN", 0);
    }

    private FloatingFeatureHooks() {
    }

    public static void dlog(String msg) {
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

    private static int getIntProp(String primary, String fallback, int defaultValue) {
        String value = SystemProperties.get(primary, "");
        if (!value.isEmpty()) {
            return SystemProperties.getInt(primary, defaultValue);
        }
        return SystemProperties.getInt(fallback, defaultValue);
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
        String value;
        if (STRING_FEATURES.containsKey(featureName)) {
            value = STRING_FEATURES.get(featureName);
        } else if ("SEC_FLOATING_FEATURE_LAUNCHER_CONFIG_ANIMATION_TYPE".equals(featureName)) {
            int animType = getIntProp("persist.sys.lti.launcher_anim_type", "persist.sys.unica.launcher_anim_type", ANIMATION_MASS);
            switch (animType) {
                case ANIMATION_HIGH_END:
                    value = "HighEnd";
                    break;
                case ANIMATION_MASS:
                    value = "Mass";
                    break;
                case ANIMATION_LOW_END:
                    value = "LowEnd";
                    break;
                default:
                    value = "LowestEnd";
                    break;
            }
        } else {
            value = null;
        }
        if (value != null) {
            dlog("Spoofing \"" + featureName + "\" to \"" + value + "\"");
        }
        return value;
    }
}
