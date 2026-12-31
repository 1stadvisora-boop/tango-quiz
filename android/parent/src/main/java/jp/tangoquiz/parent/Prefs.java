package jp.tangoquiz.parent;

import android.content.Context;
import android.content.SharedPreferences;

/** 通知の設定(共有先URL・確認時刻・ON/OFF・なまえ)を端末に保存する */
public final class Prefs {
    private static SharedPreferences p(Context c) { return c.getSharedPreferences("notify", Context.MODE_PRIVATE); }
    public static String url(Context c) { return p(c).getString("url", ""); }
    public static String child(Context c) { return p(c).getString("child", ""); }
    public static int hour(Context c) { return p(c).getInt("hour", 20); }
    public static int minute(Context c) { return p(c).getInt("minute", 0); }
    public static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }
    public static String last(Context c) { return p(c).getString("last", ""); }
    public static void setLast(Context c, String s) { p(c).edit().putString("last", s).apply(); }
    public static void save(Context c, String url, String child, int hour, int minute, boolean enabled) {
        p(c).edit().putString("url", url).putString("child", child).putInt("hour", hour).putInt("minute", minute).putBoolean("enabled", enabled).apply();
    }
}
