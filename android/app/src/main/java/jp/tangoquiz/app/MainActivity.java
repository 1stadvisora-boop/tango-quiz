package jp.tangoquiz.app;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String ttsStatus = "初期化中";

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initTts();
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        // アプリ内のファイルを https://appassets.androidplatform.net/assets/ として配信(localStorage が安定して使える)
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                return loader.shouldInterceptRequest(req.getUrl());
            }
        });
        web.addJavascriptInterface(new Bridge(), "AndroidTTS");
        setContentView(web);
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
    }

    private void initTts() {
        ttsStatus = "初期化中";
        tts = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS) { ttsStatus = "読み上げエンジンを起動できません(設定→テキスト読み上げ で Google音声サービス を選択)"; ttsReady = false; return; }
            int r = tts.setLanguage(Locale.US);
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) r = tts.setLanguage(Locale.ENGLISH);
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                // 英語データが無くても、エンジン標準の声で読み上げを試みる
                ttsStatus = "英語の音声データがありません(設定→テキスト読み上げ→音声データをインストール)";
            } else {
                ttsStatus = "OK";
            }
            ttsReady = true;
        });
    }

    class Bridge {
        @JavascriptInterface
        public boolean available() { return ttsReady; }
        @JavascriptInterface
        public String status() {
            String eng = "";
            try { eng = (tts != null && tts.getDefaultEngine() != null) ? " / エンジン: " + tts.getDefaultEngine() : ""; } catch (Exception e) {}
            return ttsStatus + eng;
        }
        @JavascriptInterface
        public boolean ready() { return ttsReady; }
        @JavascriptInterface
        public void restart() { runOnUiThread(() -> { try { if (tts != null) tts.shutdown(); } catch (Exception e) {} initTts(); }); }
        @JavascriptInterface
        public boolean speak(String text, float rate) {
            if (!ttsReady || tts == null) return false;
            try {
                tts.setSpeechRate(rate);
                int r = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tango");
                if (r != TextToSpeech.SUCCESS) { ttsStatus = "再生エラー(" + r + ")"; restart(); return false; }
                return true;
            } catch (Exception e) { ttsStatus = "再生エラー: " + e.getMessage(); return false; }
        }
    }

    @Override
    public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    @Override
    protected void onDestroy() { if (tts != null) { tts.stop(); tts.shutdown(); } super.onDestroy(); }
}
