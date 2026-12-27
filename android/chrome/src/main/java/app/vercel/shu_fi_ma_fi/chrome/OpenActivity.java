package app.vercel.shu_fi_ma_fi.chrome;

import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.google.androidbrowserhelper.trusted.LauncherActivity;
import com.google.androidbrowserhelper.trusted.TwaLauncher;

/**
 * بيفتح الموقع دغري بالكروم وبكل الشاشة، بلا سؤال «افتح بواسطة». الكروم قديم وما بيعرف هالطريقة:
 * بيفتح عادي مع شريط العنوان. ما في كروم أبداً: منقولها ومنفتح محلّ تنزيلو.
 */
public class OpenActivity extends LauncherActivity {
    @Override
    protected TwaLauncher.FallbackStrategy getFallbackStrategy() {
        return (context, builder, browser, done) -> {
            if (browser != null) {
                TwaLauncher.CCT_FALLBACK_STRATEGY.launch(context, builder, browser, done);
                return;
            }
            Toast.makeText(context, R.string.need_chrome, Toast.LENGTH_LONG).show();
            if (!go("market://details?id=com.android.chrome")) go("https://shu-fi-ma-fi.vercel.app/");
            if (done != null) done.run();
        };
    }

    private boolean go(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
