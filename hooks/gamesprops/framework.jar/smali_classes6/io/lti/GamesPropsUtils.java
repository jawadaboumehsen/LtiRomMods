package io.lti;

import android.content.Context;
import android.os.Build;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.Log;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class GamesPropsUtils {
    private static final String TAG = "GamesPropsUtils";
    private static final boolean DEBUG = false;

    private static final Map<String, Map<String, Object>> propsToChange = new HashMap<>();
    private static final Map<String, String[]> packagesToChange = new HashMap<>();

    static {
        propsToChange.put("BS4", createBS4Props());
        packagesToChange.put("BS4", new String[] {
                "com.proximabeta.mf.uamo"
        });

        propsToChange.put("F5", createF5Props());
        packagesToChange.put("F5", new String[] {
                "com.dts.freefiremax",
                "com.dts.freefireth",
                "com.mobile.legends"
        });

        propsToChange.put("MI11TP", createMI11TPProps());
        packagesToChange.put("MI11TP", new String[] {
                "com.ea.gp.apexlegendsmobilefps",
                "com.levelinfinite.hotta.gp",
                "com.supercell.clashofclans",
                "com.vng.mlbbvn"
        });

        propsToChange.put("MI13P", createMI13PProps());
        packagesToChange.put("MI13P", new String[] {
                "com.levelinfinite.sgameGlobal",
                "com.tencent.tmgp.sgame"
        });

        propsToChange.put("OP8P", createOP8PProps());
        packagesToChange.put("OP8P", new String[] {
                "com.netease.lztgglobal",
                "com.riotgames.league.wildrift",
                "com.riotgames.league.wildrifttw",
                "com.riotgames.league.wildriftvn",
                "com.riotgames.league.teamfighttactics",
                "com.riotgames.league.teamfighttacticstw",
                "com.riotgames.league.teamfighttacticsvn"
        });

        propsToChange.put("OP9P", createOP9PProps());
        packagesToChange.put("OP9P", new String[] {
                "com.epicgames.fortnite",
                "com.epicgames.portal",
                "com.tencent.lolm"
        });

        propsToChange.put("ROG6", createROG6Props());
        packagesToChange.put("ROG6", new String[] {
                "com.ea.gp.fifamobile",
                "com.gameloft.android.ANMP.GloftA9HM",
                "com.madfingergames.legends",
                "com.pearlabyss.blackdesertm.gl",
                "com.pearlabyss.blackdesertm"
        });

        propsToChange.put("ROG6D", createROG6DProps());
        packagesToChange.put("ROG6D", new String[] {
                "com.proxima.dfm"
        });

        propsToChange.put("S24U", createS24UProps());
        packagesToChange.put("S24U", new String[] {
                "com.blizzard.diablo.immortal",
                "com.pubg.imobile",
                "com.pubg.krmobile",
                "com.rekoo.pubgm",
                "com.tencent.ig",
                "com.tencent.tmgp.pubgmhd",
                "com.vng.pubgmobile"
        });

        propsToChange.put("LenovoY700", createLenovoY700Props());
        packagesToChange.put("LenovoY700", new String[] {
                "com.activision.callofduty.shooter",
                "com.garena.game.codm",
                "com.tencent.tmgp.kr.codm",
                "com.vng.codmvn"
        });
    }

    private GamesPropsUtils() {
    }

    private static Map<String, Object> createBS4Props() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "blackshark");
        map.put("DEVICE", "penrose");
        map.put("MANUFACTURER", "blackshark");
        map.put("MODEL", "SHARK PRS-A0");
        return map;
    }

    private static Map<String, Object> createF5Props() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "POCO");
        map.put("DEVICE", "marble");
        map.put("MANUFACTURER", "Xiaomi");
        map.put("MODEL", "23049PCD8G");
        return map;
    }

    private static Map<String, Object> createMI11TPProps() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "Xiaomi");
        map.put("DEVICE", "vili");
        map.put("MANUFACTURER", "Xiaomi");
        map.put("MODEL", "2107113SI");
        return map;
    }

    private static Map<String, Object> createMI13PProps() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "Xiaomi");
        map.put("DEVICE", "nuwa");
        map.put("MANUFACTURER", "Xiaomi");
        map.put("MODEL", "2210132C");
        return map;
    }

    private static Map<String, Object> createOP8PProps() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "OnePlus");
        map.put("DEVICE", "OnePlus8Pro");
        map.put("MANUFACTURER", "OnePlus");
        map.put("MODEL", "IN2020");
        return map;
    }

    private static Map<String, Object> createOP9PProps() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "OnePlus");
        map.put("DEVICE", "OnePlus9Pro");
        map.put("MANUFACTURER", "OnePlus");
        map.put("MODEL", "LE2123");
        return map;
    }

    private static Map<String, Object> createROG6Props() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "asus");
        map.put("DEVICE", "AI2201");
        map.put("MANUFACTURER", "asus");
        map.put("MODEL", "ASUS_AI2201");
        return map;
    }

    private static Map<String, Object> createROG6DProps() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "asus");
        map.put("DEVICE", "AI2203_C");
        map.put("MANUFACTURER", "asus");
        map.put("MODEL", "ASUS_AI2203_C");
        return map;
    }

    private static Map<String, Object> createS24UProps() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "samsung");
        map.put("DEVICE", "e3q");
        map.put("MANUFACTURER", "samsung");
        map.put("MODEL", "SM-S928B");
        return map;
    }

    private static Map<String, Object> createLenovoY700Props() {
        Map<String, Object> map = new HashMap<>();
        map.put("BRAND", "Lenovo");
        map.put("DEVICE", "TB-9707F");
        map.put("MANUFACTURER", "Lenovo");
        map.put("MODEL", "Lenovo TB-9707F");
        return map;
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

    private static void setPropValue(String key, Object value) {
        try {
            dlog("Defining prop " + key + " to " + value);
            Field field = Build.class.getDeclaredField(key);
            field.setAccessible(true);
            field.set(null, value);
            field.setAccessible(false);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.e(TAG, "Failed to set prop " + key, e);
        }
    }

    public static void setProps(Context context) {
        if (context == null) {
            return;
        }
        String packageName = context.getPackageName();
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        if (!getBoolProp("persist.sys.lti.gamehooks", "persist.sys.unica.gamehooks", true)) {
            return;
        }
        for (Map.Entry<String, String[]> entry : packagesToChange.entrySet()) {
            if (Arrays.asList(entry.getValue()).contains(packageName)) {
                dlog("Defining props for: " + packageName);
                Map<String, Object> props = propsToChange.get(entry.getKey());
                if (props != null) {
                    for (Map.Entry<String, Object> prop : props.entrySet()) {
                        setPropValue(prop.getKey(), prop.getValue());
                    }
                }
                return;
            }
        }
    }
}
