package app.vercel.shu_fi_ma_fi.twa;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;

/**
 * التلفزيون محرّك عرضو (Android System WebView) قديم أو مش موجود: منقول شو المشكلة وكيف بتنحلّ،
 * بدل ما نهرب عالمتصفّح بلا ولا كلمة.
 */
class OldEngine extends LinearLayout {
    private static final String GOOGLE = "com.google.android.webview";
    private final float u;

    /** @param found نسخة المحرّك، أو 0 إذا ما في. */
    OldEngine(Context c, boolean en, int found, int need, Runnable browser) {
        super(c);
        float h = getResources().getDisplayMetrics().heightPixels;
        float w = getResources().getDisplayMetrics().widthPixels;
        u = Math.min(h / 100, w / 100);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setBackgroundColor(c.getColor(R.color.paper));
        setLayoutDirection(en ? LAYOUT_DIRECTION_LTR : LAYOUT_DIRECTION_RTL);

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(px(5), px(4), px(5), px(5));
        card.setBackground(paper(0xFFE9DFC6, 0));
        addView(card, new LayoutParams(Math.round(Math.min(.92f * w, 140 * u)),
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout logo = new LinearLayout(c);
        logo.setLayoutDirection(LAYOUT_DIRECTION_RTL);
        for (int i = 1; i <= 4; i++) {
            ImageView v = new ImageView(c);
            try (InputStream in = c.getAssets().open("game/img/clg/ld/t" + i + ".webp")) {
                v.setImageBitmap(BitmapFactory.decodeStream(in));
            } catch (IOException ignored) {
                // بلا صورة
            }
            logo.addView(v, new LayoutParams(px(15), px(15)));
        }
        card.addView(logo);

        Typeface big = Typeface.DEFAULT_BOLD;
        try {
            big = Typeface.createFromAsset(c.getAssets(), "ld/lalezar.ttf");
        } catch (RuntimeException ignored) {
            // خطّ الجهاز
        }
        text(card, en ? "This TV needs one small update" : "هالتلفزيون بدّو تحديث صغير", 7, big);
        String what = en
                ? found > 0 ? "its version here is " + found + ", and the game needs " + need + " or newer"
                        : "it is missing or turned off here"
                : found > 0 ? "نسختها هون " + found + "، واللعبة بدها " + need + " أو أجدد"
                        : "وهون مش موجودة أو مطفية";
        text(card, en
                ? "The game is drawn by a part of Android called \"Android System WebView\": " + what
                        + ".\n\n1. Press the button and update it from Google Play.\n"
                        + "2. Come back and open the game.\n"
                        + "No update? Install the other version of the game, \"with Chrome\"."
                : "اللعبة بتنعرض بقطعة من الأندرويد اسمها «Android System WebView»: " + what
                        + ".\n\n1. اكبسوا الزرّ وحدّثوها من Google Play.\n"
                        + "2. ارجعوا افتحوا اللعبة.\n"
                        + "ما في تحديث؟ ركّبوا النسخة التانية من اللعبة: «شوفي مافي كروم».", 4, Typeface.DEFAULT);

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, px(4), 0, 0);
        card.addView(row, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        Button up = button(row, en ? "Update it" : "حدّثوها", 0xFFE0A93B, 0xFF2A160B);
        up.setOnClickListener(v -> {
            if (!store()) Toast.makeText(c, en ? "Google Play is not on this TV"
                    : "Google Play مش موجود عهالتلفزيون", Toast.LENGTH_LONG).show();
        });
        button(row, en ? "Open in the browser" : "افتحوا بالمتصفّح", 0xFF40220F, 0xFFF3EAD3)
                .setOnClickListener(v -> browser.run());
        up.setFocusableInTouchMode(true);
        up.post(() -> {
            up.requestFocus();
            up.setFocusableInTouchMode(false);
        });
    }

    /** نسخة المحرّك يلّي مركّب بالجهاز، بلا ما نفتحو. */
    static int installed() {
        if (Build.VERSION.SDK_INT < 26) return 0;
        PackageInfo p = WebView.getCurrentWebViewPackage();
        String v = p == null || p.versionName == null ? "" : p.versionName.split("\\.")[0];
        return v.matches("\\d{1,4}") ? Integer.parseInt(v) : 0;
    }

    private boolean store() {
        PackageInfo p = Build.VERSION.SDK_INT >= 26 ? WebView.getCurrentWebViewPackage() : null;
        // بأندرويد 7 لـ9 الكروم نفسو ممكن يكون هوي المحرّك
        String id = p != null && "com.android.chrome".equals(p.packageName) ? p.packageName : GOOGLE;
        boolean ok = go("market://details?id=" + id)
                || go("https://play.google.com/store/apps/details?id=" + id);
        android.util.Log.i("ShuFiMaFi", "update button, store opened: " + ok);
        return ok;
    }

    private boolean go(String url) {
        try {
            getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private int px(float n) {
        return Math.round(n * u);
    }

    private void text(ViewGroup to, String t, float size, Typeface f) {
        TextView v = new TextView(getContext());
        v.setText(t);
        v.setTextColor(0xFF2A160B);
        v.setTypeface(f);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * u);
        v.setLineSpacing(0, 1.15f);
        v.setPadding(0, px(1.5f), 0, 0);
        to.addView(v, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private Button button(LinearLayout to, String t, int back, int ink) {
        Button b = new Button(getContext());
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(ink);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextSize(TypedValue.COMPLEX_UNIT_PX, 4.4f * u);
        b.setPadding(px(3), px(1.5f), px(3), px(1.5f));
        b.setStateListAnimator(null);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, paper(back, 0xFFA32528));
        s.addState(new int[]{}, paper(back, 0));
        b.setBackground(s);
        LayoutParams l = new LayoutParams(0, px(12), 1);
        l.setMargins(px(1.5f), 0, px(1.5f), 0);
        to.addView(b, l);
        return b;
    }

    private GradientDrawable paper(int color, int edge) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(1.2f * u);
        if (edge != 0) g.setStroke(px(1), edge);
        return g;
    }
}
