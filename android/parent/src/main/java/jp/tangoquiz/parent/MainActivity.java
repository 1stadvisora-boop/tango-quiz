package jp.tangoquiz.parent;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) { return loader.shouldInterceptRequest(req.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, u)); return true; // 外部リンクはブラウザで
            }
        });
        web.addJavascriptInterface(new Bridge(), "AndroidNotify");
        setContentView(web);
        web.loadUrl("https://appassets.androidplatform.net/assets/parent.html");
        Scheduler.schedule(this);
    }

    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    /** parent.html から呼ばれる */
    public class Bridge {
        @JavascriptInterface public void configure(String url, String child, int hour, int minute, boolean enabled) {
            Prefs.save(MainActivity.this, url, child, hour, minute, enabled);
            Scheduler.schedule(MainActivity.this);
        }
        @JavascriptInterface public String status() {
            boolean en = Prefs.enabled(MainActivity.this);
            boolean notifOk = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            return String.format(Locale.JAPAN, "{\"enabled\":%b,\"hour\":%d,\"minute\":%d,\"child\":%s,\"notifOk\":%b,\"exact\":%b,\"last\":%s}",
                    en, Prefs.hour(MainActivity.this), Prefs.minute(MainActivity.this), q(Prefs.child(MainActivity.this)), notifOk, Scheduler.exactAllowed(MainActivity.this), q(Prefs.last(MainActivity.this)));
        }
        @JavascriptInterface public void testNow() {
            new Thread(() -> { String r = CheckReceiver.run(MainActivity.this, true); runOnUiThread(() -> web.evaluateJavascript("window.onNotifyTest && window.onNotifyTest(" + q(r) + ")", null)); }).start();
        }
        @JavascriptInterface public void openSettings() {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        }
        @JavascriptInterface public void openExactAlarmSettings() {
            if (Build.VERSION.SDK_INT >= 31) startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
        }
        private String q(String s) { return "\"" + (s == null ? "" : s).replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""; }
    }
}
