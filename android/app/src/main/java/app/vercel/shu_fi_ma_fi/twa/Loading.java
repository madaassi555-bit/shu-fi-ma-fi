package app.vercel.shu_fi_ma_fi.twa;

import android.animation.Keyframe;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;

/**
 * شاشة التحميل: ورق أحمر ونجمة، كلمات الاسم بتطير وبتخبط بمحلّها، وأشيا الألعاب بتطلع عالجنبين،
 * وبالآخر الورق بينفتح متل البرداية واللعبة وراه. نفس المشهد بالموقع: #ldr بـindex.html.
 *
 * Only transforms and opacity move, so it stays smooth on a weak TV. The pictures are the game's own
 * files (assets/game/img/clg/ld).
 */
class Loading extends ViewGroup {
    private static final String[] AR = {
            "عم منحمّي الدولاب…", "عم منخبّي الأجوبة عن الغشّاشين…",
            "عم مندوّر عالريموت تحت الكنباية…", "القهوة عالنار، دقيقة وواصلة…",
            "عم منذكّر الحكم يكون عادل…", "عم منلمّع الكاس للفايز…", "تيتا عم تراجع الأسئلة…",
            "عم منقنع الخسران إنها مجرّد لعبة…", "جيبوا البزورات، قرّبنا…",
            "مين أخد محلّي عالكنباية؟", "عم منعدّ اللاعبين… واحد بعدو بالمطبخ…",
            "سامحونا يا جيران، رح يعلى الصوت…", "خدوا نفس، رح نبلّش…", "عم منجرّب الجرس… زابط!"};
    private static final String[] EN = {
            "Warming up the wheel…", "Hiding the answers from the cheaters…",
            "Looking for the remote under the couch…", "The coffee is on the stove, one minute…",
            "Reminding the judge to be fair…", "Polishing the cup for the winner…",
            "Teta is checking the questions…", "Telling the loser it is only a game…",
            "Bring the bzourat, almost there…", "Who took my place on the couch?",
            "Counting players… one is still in the kitchen…",
            "Sorry neighbours, it is about to get loud…", "Take a deep breath, here we go…",
            "Testing the buzzer… it works!"};
    /** محلّ كل كلمة من نصّ الاسم (بوحدة u)، ومن وين بتطير (بعرض وعلو الشاشة)، وبرمتها. */
    private static final float[][] TILE = {
            {15.6f, -14f, .6f, -.6f, 30}, {-15.4f, -14.5f, -.6f, -.5f, -30},
            {15.3f, 14.5f, .6f, .6f, -25}, {-15.6f, 15.3f, -.6f, .6f, 25}};
    private static final int CREAM = 0xFFE9DFC6;

    private final ImageView red = pic(), star = pic(), cream = pic();
    private final ImageView[] side = {pic(), pic()}, tile = {pic(), pic(), pic(), pic()};
    private final Bitmap[] thing = new Bitmap[8];
    private final View flat;
    private final TextView line;
    private final Bar bar;
    private final String[] lines;
    private int said, shown;
    private long landed;
    private boolean over;
    private float u;
    /** الأصوات: خبطة، طلعة، إيقاع، فتحة. انعملوا من نفس كود الموقع (android/tools/ld-sound.js). */
    private static final int[] RAW = {R.raw.ld_slam, R.raw.ld_pop, R.raw.ld_loop, R.raw.ld_open};
    private static final int SLAM = 0, POP = 1, LOOP = 2, OPEN = 3;
    private final int[] snd = new int[4];
    private SoundPool pool;
    private int beat;
    private int heard;

    Loading(Context c, SharedPreferences keep) {
        super(c);
        boolean en = keep.getBoolean("en", false);
        lines = en ? EN : AR;
        said = keep.getInt("line", 0);
        keep.edit().putInt("line", (said + 3) % lines.length).apply();

        red.setScaleType(ImageView.ScaleType.CENTER_CROP);
        red.setBackgroundColor(c.getColor(R.color.paper));
        red.setImageBitmap(load("red"));
        star.setImageBitmap(load("star"));
        cream.setScaleType(ImageView.ScaleType.FIT_XY);
        cream.setImageBitmap(load("cream"));
        flat = new View(c);
        flat.setBackgroundColor(CREAM);
        bar = new Bar(c, en);
        line = new TextView(c);
        line.setTextColor(0xFF2A160B);
        line.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        line.setIncludeFontPadding(false);
        line.setAlpha(0);
        try {
            line.setTypeface(Typeface.createFromAsset(c.getAssets(), "ld/lalezar.ttf"));
        } catch (RuntimeException ignored) {
            // خطّ الجهاز
        }
        for (View v : new View[]{red, star, flat, cream, side[0], side[1],
                tile[0], tile[1], tile[2], tile[3], bar, line}) {
            addView(v);
        }
        for (View v : tile) v.setAlpha(0);
        for (View v : side) v.setAlpha(0);
        ObjectAnimator turn = ObjectAnimator.ofFloat(star, ROTATION, 0, 360);
        turn.setDuration(60000);
        turn.setRepeatCount(ValueAnimator.INFINITE);
        turn.setInterpolator(new LinearInterpolator());
        turn.start();
        bar.to(.1f, 700);
        if (keep.getBoolean("sound", true)) {
            pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            // من هلّق، مش مع أوّل خبطة: بتتحضّر عمهل، وعجهاز بطيء كانت أوّل خبطة تطلع ساكتة
            for (int i = 0; i < 4; i++) snd[i] = pool.load(c, RAW[i], 1);
        }
    }

    /** @return رقم الصوت الشغّال، أو 0 إذا ما في صوت أو بعدو ما تحضّر. */
    private int sound(int k, int loop) {
        int id = pool == null || snd[k] == 0 ? 0 : pool.play(snd[k], 1, 1, 1, loop, 1);
        if (id != 0) heard++;
        if (k == OPEN) android.util.Log.i("ShuFiMaFi", "loading sounds played: " + heard);
        return id;
    }

    /** التطبيق راح لورا أو خلصت الشاشة. */
    void quiet() {
        if (pool != null) pool.release();
        pool = null;
    }

    private ImageView pic() {
        return new ImageView(getContext());
    }

    private Bitmap load(String n) {
        try (InputStream in = getContext().getAssets().open("game/img/clg/ld/" + n + ".webp")) {
            return BitmapFactory.decodeStream(in);
        } catch (IOException | OutOfMemoryError e) {
            return null;
        }
    }

    /** محرّك العرض جاهز: من هون ورايح الشاشة فاضية للحركة. */
    void play() {
        progress(5);
        new Thread(() -> {
            final Bitmap[] t = new Bitmap[4];
            for (int i = 0; i < 4; i++) t[i] = load("t" + (i + 1));
            post(() -> fly(t));
            for (int i = 0; i < 8 && !over; i++) thing[i] = load("o" + (i + 1));
        }).start();
    }

    private void fly(Bitmap[] t) {
        if (over) return;
        for (int i = 0; i < 4; i++) {
            final View v = tile[i];
            tile[i].setImageBitmap(t[i]);
            float[] p = TILE[i];
            ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                    path(TRANSLATION_X, p[2] * getWidth(), 0, 0),
                    path(TRANSLATION_Y, p[3] * getHeight(), 0, 0),
                    path(ROTATION, p[4], 0, 0),
                    path(SCALE_X, 1.9f, .9f, 1), path(SCALE_Y, 1.9f, .9f, 1),
                    PropertyValuesHolder.ofKeyframe(ALPHA, Keyframe.ofFloat(0, 0),
                            Keyframe.ofFloat(.35f, 1), Keyframe.ofFloat(1, 1)));
            a.setDuration(460);
            a.setStartDelay(100 + i * 220);
            a.setInterpolator(new AccelerateInterpolator(.8f));
            a.start();
            postDelayed(() -> {
                if (!over) sound(SLAM, 0);
            }, 100 + i * 220 + 130);
            // خبطة صغيرة وقت توصل
            postDelayed(() -> {
                if (over) return;
                setTranslationY(1.1f * u);
                animate().translationY(0).setDuration(110).start();
            }, 100 + i * 220 + 360);
        }
        landed = SystemClock.uptimeMillis() + 1500;
        postDelayed(() -> {
            if (!over) beat = sound(LOOP, -1);
        }, 1550);
        postDelayed(this::talk, 300);
        postDelayed(this::hop, 2600);
        postDelayed(this::pop, 1500);
    }

    private static PropertyValuesHolder path(android.util.Property<View, Float> p,
                                             float a, float b, float c) {
        return PropertyValuesHolder.ofKeyframe(p, Keyframe.ofFloat(0, a),
                Keyframe.ofFloat(.72f, b), Keyframe.ofFloat(1, c));
    }

    /** موجة صغيرة عالكلمات كل كم ثانية. */
    private void hop() {
        if (over) return;
        for (int i = 0; i < 4; i++) {
            final View v = tile[i];
            v.animate().translationY(-2.4f * u).rotation(-3).setStartDelay(i * 150).setDuration(150)
                    .withEndAction(() -> v.animate().translationY(0).rotation(0).setStartDelay(0)
                            .setInterpolator(new OvershootInterpolator(3)).setDuration(260).start())
                    .start();
        }
        postDelayed(this::hop, 3600);
    }

    /** شي من الألعاب بيطلع، مرّة عاليسار ومرّة عاليمين. */
    private void pop() {
        if (over) return;
        Bitmap b = thing[shown % 8];
        if (b != null) {
            ImageView v = side[u * 100 > getWidth() ? 0 : shown % 2];
            v.animate().alpha(0).scaleX(.7f).scaleY(.7f).setInterpolator(null).setDuration(160)
                    .withEndAction(() -> {
                        if (over) return;
                        sound(POP, 0);
                        v.setImageBitmap(b);
                        v.setScaleX(.5f);
                        v.setScaleY(.5f);
                        v.setRotation(-14);
                        v.animate().alpha(1).scaleX(1).scaleY(1).rotation(-2)
                                .setInterpolator(new OvershootInterpolator(2.4f)).setDuration(360)
                                .start();
                    }).start();
            shown++;
        }
        postDelayed(this::pop, b == null ? 200 : 1150);
    }

    private void talk() {
        if (over) return;
        line.animate().alpha(0).translationY(-1.5f * u).setDuration(180).withEndAction(() -> {
            if (over) return;
            // النقط التلاتة بهالخطّ بتطلع نقطة وحدة
            line.setText(lines[said++ % lines.length].replace("…", "..."));
            line.setTranslationY(2 * u);
            line.animate().alpha(1).translationY(0).setDuration(240).start();
        }).start();
        postDelayed(this::talk, 2700);
    }

    /** @param pc شو نقرا من صفحة اللعبة، من 0 لـ100. */
    void progress(int pc) {
        if (!over) bar.to(.15f + .7f * pc / 100, 1600);
    }

    /** اللعبة جاهزة: منخلّص الخبطات، ومنفتح الورق. */
    void open(Runnable end) {
        long wait = Math.max(0, landed - SystemClock.uptimeMillis());
        bar.to(1, wait + 100);
        postDelayed(() -> {
            if (over) return;
            over = true;
            if (pool != null && beat != 0) pool.stop(beat);
            sound(OPEN, 0);
            float h = getHeight();
            leave(red, -1.2f * h);
            leave(star, -1.2f * h);
            leave(flat, .6f * h);
            leave(cream, .6f * h);
            leave(bar, .6f * h);
            leave(line, .6f * h);
            for (View v : tile) {
                v.animate().scaleX(1.25f).scaleY(1.25f).alpha(0).setStartDelay(0).setDuration(280)
                        .setInterpolator(new DecelerateInterpolator()).withEndAction(null).start();
            }
            for (View v : side) v.animate().alpha(0).setDuration(180).withEndAction(null).start();
            postDelayed(end, 480);
        }, wait + 60);
    }

    private static void leave(View v, float y) {
        v.animate().translationY(y).setStartDelay(0).setDuration(450)
                .setInterpolator(new AccelerateInterpolator(1.6f)).withEndAction(null).start();
    }

    @Override
    protected void onDetachedFromWindow() {
        over = true;
        super.onDetachedFromWindow();
        // منترك آخر رنّة تكمّل
        new Handler(Looper.getMainLooper()).postDelayed(this::quiet, 1600);
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
    }

    @Override
    protected void onLayout(boolean ch, int l, int t, int r, int b) {
        float w = r - l, h = b - t;
        boolean up = h >= w; // التلفون واقف
        u = Math.min(h / 100, w / 80);
        float x = w / 2, y = (up ? .35f : .41f) * h, m = 3 * u;
        put(red, -m, -m, w + m, h + m);
        put(flat, -m, (up ? .6f : .68f) * h, w + m, h + m);
        at(star, x, y, 150 * u);
        float cw = Math.max(1.04f * w, 1.37f * h), ct = (up ? .5f : .57f) * h;
        put(cream, x - cw / 2, ct, x + cw / 2, ct + cw * 7 / 16);
        if (up) {
            at(side[0], x, .665f * h, Math.min(32 * u, .175f * h));
            at(side[1], x, .67f * h, 0);
        } else {
            at(side[0], w / 4 - 16 * u, .4f * h, 38 * u);
            at(side[1], w * 3 / 4 + 16 * u, .4f * h, 38 * u);
        }
        for (int i = 0; i < 4; i++) at(tile[i], x + TILE[i][0] * u, y + TILE[i][1] * u, 36.6f * u);
        float by = .785f * h;
        put(bar, x - 26 * u, by, x + 26 * u, by + 2.8f * u);
        line.setTextSize(TypedValue.COMPLEX_UNIT_PX, (up ? 6.4f : 5.6f) * u);
        put(line, .04f * w, by + 5 * u, .96f * w, by + 23 * u);
    }

    private static void at(View v, float x, float y, float s) {
        put(v, x - s / 2, y - s / 2, x + s / 2, y + s / 2);
    }

    private static void put(View v, float l, float t, float r, float b) {
        int w = Math.round(r - l), h = Math.round(b - t), x = Math.round(l), y = Math.round(t);
        v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        v.layout(x, y, x + w, y + h);
    }

    /** الشريط: بنّي وبيتعبّى دهبي، من اليمين بالعربي. */
    private static class Bar extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final boolean ltr;
        private float v = .03f;
        private ValueAnimator a;

        Bar(Context c, boolean ltr) {
            super(c);
            this.ltr = ltr;
            setRotation(-.6f);
        }

        void to(float x, long ms) {
            if (x <= v) return;
            if (a != null) a.cancel();
            a = ValueAnimator.ofFloat(v, x).setDuration(ms);
            a.setInterpolator(new DecelerateInterpolator());
            a.addUpdateListener(n -> {
                v = (float) n.getAnimatedValue();
                invalidate();
            });
            a.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), g = h * .18f, in = (w - 2 * g) * v;
            p.setColor(0xFF40220F);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, g, g, p);
            p.setColor(0xFFE0A93B);
            r.set(ltr ? g : w - g - in, g, ltr ? g + in : w - g, h - g);
            c.drawRect(r, p);
        }
    }
}
