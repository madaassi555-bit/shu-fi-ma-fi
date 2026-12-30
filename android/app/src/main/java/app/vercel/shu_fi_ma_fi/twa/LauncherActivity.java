package app.vercel.shu_fi_ma_fi.twa;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInstaller;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * شوفي مافي كتطبيق مستقلّ: ملفّات اللعبة جوّا الـAPK (assets/game)، وبتنفتح بشاشة التطبيق، بلا كروم وبلا موقع.
 *
 * The game keeps the site's address as its origin, but every request to that address is answered
 * from the APK; the site itself is never loaded. The address is only what the QR code shows, so
 * phones join from their own browser. The internet is used for the phones' connection (PeerJS)
 * and for asking GitHub whether there is a newer app.
 */
public class LauncherActivity extends Activity {
    private static final String HOST = "shu-fi-ma-fi.vercel.app";
    private static final String HOME = "https://" + HOST + "/";
    private static final String RELEASES =
            "https://github.com/madaassi555-bit/shu-fi-ma-fi/releases/";
    private static final String INSTALL = "app.vercel.shu_fi_ma_fi.twa.INSTALL";
    /** أقدم محرّك عرض بيعرف الـCSS تبع اللعبة (:where). */
    private static final int MIN_ENGINE = 88;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private WebView web;
    private Loading loading;
    private OldEngine old;
    private final long born = SystemClock.uptimeMillis();
    private SharedPreferences keep;
    private TextToSpeech tts;
    private boolean ttsReady;
    private boolean updating;
    private BroadcastReceiver installResult;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        root = new FrameLayout(this);
        root.setBackgroundColor(getColor(R.color.bg));
        setContentView(root);
        fullScreen();
        if (Build.VERSION.SDK_INT >= 30) {
            // الكيبورد ما يغطّي محلّ الكتابة
            root.setOnApplyWindowInsetsListener((v, in) -> {
                v.setPadding(0, 0, 0, in.getInsets(WindowInsets.Type.ime()).bottom);
                return WindowInsets.CONSUMED;
            });
        }
        installResult = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                onInstallStatus(i);
            }
        };
        IntentFilter f = new IntentFilter(INSTALL);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(installResult, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(installResult, f);
        }

        // الورق بينرسم أوّل، وبعدو محرّك العرض: فتحو بيوقّف خيط الواجهة شي ثانية عالتلفزيونات الضعيفة،
        // والورق إلو خيطو لحالو فما بيوقف معو
        // تحميل المحرّك نفسه بيبلّش من هلّق على جنب، والورق عم ينرسم
        final Context app = getApplicationContext();
        new Thread(() -> {
            try {
                WebSettings.getDefaultUserAgent(app);
            } catch (RuntimeException ignored) {
                // ما في WebView: openGame بيقول شو العمل
            }
        }).start();
        keep = getPreferences(MODE_PRIVATE);
        loading = new Loading(this, keep);
        root.addView(loading, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ui.postDelayed(this::hideLoading, 20000);
        loading.postOnAnimation(() -> loading.postOnAnimation(() -> {
            if (isFinishing() || isDestroyed() || !openGame()) return;
            if (loading != null) loading.progress(5);
        }));
    }

    /** @return false إذا محرّك العرض بالجهاز قديم: منطلّع شاشة بتقول شو العمل. */
    @SuppressLint("SetJavaScriptEnabled")
    private boolean openGame() {
        try {
            web = new WebView(this);
        } catch (RuntimeException e) { // ما في WebView بالجهاز
            web = null;
            oldEngine(0);
            return false;
        }
        WebSettings s = web.getSettings();
        int have = engine(s.getUserAgentString());
        if (have < MIN_ENGINE) {
            web.destroy();
            web = null;
            oldEngine(have);
            return false;
        }
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true);
        }
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setTextZoom(100);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        web.setBackgroundColor(Color.TRANSPARENT);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
        web.addJavascriptInterface(new Bridge(), "ShoofeeApp");
        root.addView(web, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // باللغة يلّي كانوا عم يلعبوا فيها، بلا ما تنفتح الصفحة مرّتين
        web.loadUrl(keep.getBoolean("en", false) ? HOME + "en.html" : HOME);
        web.requestFocus();
        return true;
    }

    private void oldEngine(int have) {
        Log.i("ShuFiMaFi", "old engine: " + have);
        if (loading != null) {
            root.removeView(loading);
            loading = null;
        }
        old = new OldEngine(this, keep.getBoolean("en", false), have, MIN_ENGINE, () -> {
            openInBrowser(HOME);
            finish();
        });
        root.addView(old, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private static int engine(String ua) {
        Matcher m = Pattern.compile("Chrome/(\\d+)").matcher(ua == null ? "" : ua);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** اللعبة وصورها جاهزين: بس تنرسم ورا الورق منفتح، وما مننطر كتير. */
    private void show() {
        if (loading == null) return;
        if (web == null) {
            hideLoading();
            return;
        }
        loading.progress(100);
        // مرّتين: أوّل رسمة بتطلع أوقات بلا الصور الكبيرة، ويلّي بعدها كاملة
        drawn(() -> ui.postDelayed(() -> drawn(() -> ui.postDelayed(this::hideLoading, 100)), 200));
        ui.postDelayed(this::hideLoading, 1800);
    }

    private void drawn(Runnable then) {
        if (web == null || loading == null) return;
        web.postVisualStateCallback(1, new WebView.VisualStateCallback() {
            @Override
            public void onComplete(long id) {
                then.run();
            }
        });
    }

    private void hideLoading() {
        final Loading l = loading;
        if (l == null) return;
        loading = null;
        Log.i("ShuFiMaFi", "opened after " + (SystemClock.uptimeMillis() - born) + " ms");
        l.open(() -> root.removeView(l));
    }

    @SuppressWarnings("deprecation")
    private void fullScreen() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void openInBrowser(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (RuntimeException ignored) {
            // ما في متصفّح: ما منقدر نعمل شي
        }
    }

    private void js(String code) {
        ui.post(() -> {
            if (web != null) web.evaluateJavascript(code, null);
        });
    }

    // ---------- الريموت وحياة الشاشة ----------

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        // OK عالريموت = Enter، متل ما اللعبة ناطرة
        if (e.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER) {
            e = new KeyEvent(e.getDownTime(), e.getEventTime(), e.getAction(),
                    KeyEvent.KEYCODE_ENTER, e.getRepeatCount(), e.getMetaState(),
                    e.getDeviceId(), 0, e.getFlags(), e.getSource());
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (web == null) {
            super.onBackPressed();
            return;
        }
        // اللعبة نفسها بتقرّر: بتسكّر يلّي مفتوح، أو بتسأل "بدّك تطلع؟"
        web.evaluateJavascript("window.appBack?(appBack(),1):0", r -> {
            if ("1".equals(r) || web == null) return;
            if (web.canGoBack()) web.goBack();
            else finish();
        });
    }

    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) fullScreen();
    }

    @Override
    protected void onPause() {
        if (tts != null) tts.stop();
        if (loading != null) loading.quiet();
        if (web != null) web.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (old != null && OldEngine.installed() >= MIN_ENGINE) { // رجعوا من بعد التحديث
            old = null;
            recreate();
            return;
        }
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        if (installResult != null) unregisterReceiver(installResult);
        if (tts != null) tts.shutdown();
        if (web != null) {
            root.removeView(web);
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    // ---------- اللعبة من جوّا التطبيق ----------

    private static final Map<String, String> MIME = new HashMap<>();

    static {
        MIME.put("html", "text/html");
        MIME.put("js", "text/javascript");
        MIME.put("mjs", "text/javascript");
        MIME.put("json", "application/json");
        MIME.put("png", "image/png");
        MIME.put("webp", "image/webp");
        MIME.put("jpg", "image/jpeg");
        MIME.put("svg", "image/svg+xml");
        MIME.put("woff2", "font/woff2");
    }

    private WebResourceResponse fromApp(Uri u) {
        String p = u.getPath() == null || u.getPath().equals("/") ? "/index.html" : u.getPath();
        String type = MIME.get(p.substring(p.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
        Map<String, String> h = new HashMap<>();
        h.put("Cache-Control", "no-cache");
        h.put("Access-Control-Allow-Origin", "https://" + HOST);
        try {
            InputStream in = getAssets().open("game" + p);
            boolean text = type != null && (type.startsWith("text/") || type.endsWith("json"));
            return new WebResourceResponse(type == null ? "application/octet-stream" : type,
                    text ? "utf-8" : null, 200, "OK", h, in);
        } catch (IOException e) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", h,
                    new ByteArrayInputStream(new byte[0]));
        }
    }

    private class Client extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            return HOST.equals(r.getUrl().getHost()) ? fromApp(r.getUrl()) : null;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            if (HOST.equals(r.getUrl().getHost())) return false;
            openInBrowser(r.getUrl().toString());
            return true;
        }

        @Override
        public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
            // الجهاز خلصت ذاكرتو: رجّع افتح اللعبة بدل ما يطفي التطبيق
            root.removeView(v);
            v.destroy();
            web = null;
            if (!isFinishing()) openGame();
            return true;
        }
    }

    /** رسايل اللعبة (متأكّد؟ / تنبيه) بشكل تطبيق، بلا اسم موقع فوقها. */
    private class Chrome extends WebChromeClient {
        @Override
        public void onProgressChanged(WebView v, int pc) {
            if (loading != null) loading.progress(pc);
        }

        private AlertDialog.Builder box(String msg, JsResult r) {
            return new AlertDialog.Builder(LauncherActivity.this).setMessage(msg)
                    .setOnCancelListener(d -> r.cancel());
        }

        @Override
        public boolean onJsAlert(WebView v, String url, String msg, JsResult r) {
            box(msg, r).setPositiveButton("تمام", (d, w) -> r.confirm()).show();
            return true;
        }

        @Override
        public boolean onJsConfirm(WebView v, String url, String msg, JsResult r) {
            box(msg, r).setPositiveButton("إيه", (d, w) -> r.confirm())
                    .setNegativeButton("لا", (d, w) -> r.cancel()).show();
            return true;
        }
    }

    /** يلّي اللعبة فيها تطلبو من التطبيق (APP بـindex.html). */
    private class Bridge {
        @JavascriptInterface
        public String version() {
            return BuildConfig.VERSION_NAME;
        }

        @JavascriptInterface
        public void ready() {
            ui.post(LauncherActivity.this::show);
            new Thread(LauncherActivity.this::lookForUpdate).start();
        }

        /** لغة اللعبة، لشاشة التحميل المرّة الجاي. */
        @JavascriptInterface
        public void lang(String l) {
            keep.edit().putBoolean("en", "en".equals(l)).apply();
        }

        /** الصوت مطفي من جوّا اللعبة؟ شاشة التحميل كمان بتسكت المرّة الجاية. */
        @JavascriptInterface
        public void sound(boolean on) {
            keep.edit().putBoolean("sound", on).apply();
        }

        @JavascriptInterface
        public void exit() {
            ui.post(LauncherActivity.this::finish);
        }

        @JavascriptInterface
        public void say(String text) {
            ui.post(() -> speak(text));
        }

        @JavascriptInterface
        public void update() {
            ui.post(() -> {
                if (updating) return;
                updating = true;
                new Thread(LauncherActivity.this::download).start();
            });
        }
    }

    // ---------- صوت الحكم بالمافيا ----------

    private void speak(String text) {
        if (tts != null) {
            sayNow(text);
            return;
        }
        tts = new TextToSpeech(this, st -> ui.post(() -> {
            if (tts == null) return;
            ttsReady = st == TextToSpeech.SUCCESS;
            if (!ttsReady) return;
            tts.setSpeechRate(.92f);
            sayNow(text);
        }));
    }

    /** اللعبة بالعربي أو بالإنجليزي: اللغة من النصّ نفسو. */
    private void sayNow(String text) {
        if (!ttsReady) return;
        boolean ar = text.codePoints().anyMatch(c -> c >= 0x0600 && c <= 0x06FF);
        if (tts.setLanguage(ar ? new Locale("ar") : Locale.US) < TextToSpeech.LANG_AVAILABLE) return;
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "m");
    }

    // ---------- التحديث ----------

    /** "2.13" أجدد من "2.9". */
    static boolean newer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i]) : 0;
            int q = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private void lookForUpdate() {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(RELEASES + "latest").openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            String to = c.getHeaderField("Location");
            Matcher m = Pattern.compile("/apk-v(\\d+(?:\\.\\d+)*)$").matcher(to == null ? "" : to);
            if (m.find() && newer(m.group(1), BuildConfig.VERSION_NAME)) {
                js("window.appNew&&appNew('" + m.group(1) + "')");
            }
        } catch (IOException | NumberFormatException ignored) {
            // بلا إنترنت: اللعبة ماشية عادي
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private void progress(String t) {
        js("window.appUp&&appUp('" + t + "')");
    }

    private void updateFailed() {
        ui.post(() -> updating = false);
        progress("ما زبط، جرّب كمان مرّة");
    }

    /** بينزّل النسخة الجديدة، والأندرويد بيتأكّد من توقيعها وبيسأل قبل ما يركّبها. */
    private void download() {
        PackageInstaller pi = getPackageManager().getPackageInstaller();
        PackageInstaller.Session ses = null;
        HttpURLConnection c = null;
        try {
            progress("⏳ عم ينزل…");
            c = (HttpURLConnection) new URL(RELEASES + "latest/download/shu-fi-ma-fi.apk")
                    .openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            long all = c.getContentLength(), got = 0;
            PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            p.setAppPackageName(getPackageName());
            int id = pi.createSession(p);
            ses = pi.openSession(id);
            try (InputStream in = c.getInputStream();
                 OutputStream out = ses.openWrite("app", 0, all > 0 ? all : -1)) {
                byte[] b = new byte[65536];
                int n, last = -1;
                while ((n = in.read(b)) > 0) {
                    out.write(b, 0, n);
                    got += n;
                    int pc = all > 0 ? (int) (got * 100 / all) : 0;
                    if (pc / 5 != last / 5) {
                        last = pc;
                        progress("⏳ " + pc + "%");
                    }
                }
                ses.fsync(out);
            }
            Intent back = new Intent(INSTALL).setPackage(getPackageName());
            int fl = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            ses.commit(PendingIntent.getBroadcast(this, id, back, fl).getIntentSender());
            progress("🆕 حدّث اللعبة");
        } catch (IOException | RuntimeException e) {
            if (ses != null) ses.abandon();
            updateFailed();
        } finally {
            if (ses != null) ses.close();
            if (c != null) c.disconnect();
        }
    }

    @SuppressWarnings("deprecation")
    private void onInstallStatus(Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent ask = i.getParcelableExtra(Intent.EXTRA_INTENT);
            updating = false;
            if (ask == null) return;
            try {
                startActivity(ask);
            } catch (RuntimeException e) {
                updateFailed();
            }
        } else if (st == PackageInstaller.STATUS_FAILURE_ABORTED) {
            updating = false;
        } else if (st != PackageInstaller.STATUS_SUCCESS) {
            updateFailed();
        }
    }
}
