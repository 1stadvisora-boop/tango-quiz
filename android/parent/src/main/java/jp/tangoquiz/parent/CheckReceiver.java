package jp.tangoquiz.parent;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 設定時刻に共有先から記録を取り、今日の記録が無ければ通知する */
public class CheckReceiver extends BroadcastReceiver {
    public static final String CHANNEL = "study-check";

    @Override
    public void onReceive(Context c, Intent intent) {
        final PendingResult pr = goAsync();
        final boolean manual = intent != null && intent.getBooleanExtra("manual", false);
        new Thread(() -> {
            try { run(c, manual); } finally { if (!manual) Scheduler.schedule(c); pr.finish(); }
        }).start();
    }

    /** 今日の記録を確認して通知を出す。戻り値は結果の説明(画面表示用) */
    public static String run(Context c, boolean manual) {
        String url = Prefs.url(c), child = Prefs.child(c);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.JAPAN).format(new Date());
        String result;
        try {
            JSONArray items = fetch(url);
            int todayRuns = 0, todayRight = 0, todayQ = 0;
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.JAPAN);
            for (int i = 0; i < items.length(); i++) {
                JSONObject x = items.getJSONObject(i);
                if (!child.isEmpty() && !child.equals(x.optString("name"))) continue;
                if (!today.equals(f.format(new Date(x.optLong("t"))))) continue;
                todayRuns++; todayQ += x.optInt("n"); todayRight += x.optInt("r");
            }
            String who = child.isEmpty() ? "" : child + "さんの";
            if (todayRuns == 0) {
                notify(c, "本日の学習記録が確認できません", who + "今日のクイズの記録がまだありません。声をかけてあげてください。", true);
                result = "今日の記録なし → 通知しました";
            } else {
                result = String.format(Locale.JAPAN, "今日は %d回 学習済み(%d/%d問 正解)", todayRuns, todayRight, todayQ);
                if (manual) notify(c, "本日の学習は確認できました", who + result, false);
            }
        } catch (Exception e) {
            notify(c, "学習記録を確認できませんでした", "共有先に接続できません(" + e.getClass().getSimpleName() + ")。通信状態と共有先URLを確認してください。", true);
            result = "確認に失敗: " + e.getMessage();
        }
        Prefs.setLast(c, new SimpleDateFormat("M/d HH:mm", Locale.JAPAN).format(new Date()) + " " + result);
        return result;
    }

    private static JSONArray fetch(String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url + "?limit=200&_=" + System.currentTimeMillis()).openConnection();
        con.setInstanceFollowRedirects(true); con.setConnectTimeout(15000); con.setReadTimeout(20000);
        int code = con.getResponseCode();
        // Apps Script は一度 script.googleusercontent.com へリダイレクトする
        if (code / 100 == 3) {
            String loc = con.getHeaderField("Location");
            con = (HttpURLConnection) new URL(loc).openConnection();
            con.setConnectTimeout(15000); con.setReadTimeout(20000);
        }
        try (InputStream in = con.getInputStream()) {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            String body = new String(bo.toByteArray(), StandardCharsets.UTF_8);
            JSONObject j = new JSONObject(body);
            if (!j.optBoolean("ok")) throw new RuntimeException(j.optString("error", "ng"));
            return j.getJSONArray("items");
        }
    }

    static void notify(Context c, String title, String text, boolean important) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "学習チェック", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("設定した時刻に、その日の学習記録があるか確認してお知らせします");
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(pi).setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(important ? Notification.PRIORITY_HIGH : Notification.PRIORITY_DEFAULT).setDefaults(Notification.DEFAULT_ALL);
        try { nm.notify(1, b.build()); } catch (SecurityException ignored) {}
    }
}
