package app.vercel.shu_fi_ma_fi.twa;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.io.IOException;
import java.io.InputStream;

/**
 * شاشة التحميل: ورق أحمر ونجمة، كلمات الاسم بتطير وبتخبط بمحلّها، وأشيا الألعاب بتطلع عالجنبين،
 * وبالآخر الورق بينفتح متل البرداية واللعبة وراه. نفس المشهد بالموقع: #ldr بـindex.html.
 *
 * It has its own surface and its own thread. Creating the WebView and starting the game keep the main
 * thread busy for a second or more on a weak TV, and everything drawn by the main thread stands still
 * meanwhile. Here nothing depends on it: every frame is computed from the clock (draw), so a late
 * frame never slows the scene down. It is drawn by the processor (lockCanvas) on purpose:
 * lockHardwareCanvas goes through the RenderThread, which the WebView keeps busy while it starts, and
 * the scene stood still for 1.4 s on the test TV. The pictures are the game's own files (assets/game/img/clg/ld).
 */
class Loading extends SurfaceView implements SurfaceHolder.Callback, Runnable {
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
    private static final int CREAM = 0xFFF8EFDE, INK = 0xFF2A160B;
    /** أكبر رسمة: التلفزيون بيكبّرها لحالو، والرسم بيصير أخفّ. */
    private static final int MOST = 1280;
    /** الأوقات (ميلي ثانية): أوّل كلمة، بين كل كلمتين، طول الطيران، وقت يوصلوا كلّن، وطول الفتحة. */
    private static final int FIRST = 100, STEP = 220, FLY = 460, LAND = 1500, OPENING = 480;

    /** الأصوات: خبطة، طلعة، إيقاع، فتحة. انعملوا من نفس كود الموقع (android/tools/ld-sound.js). */
    private static final int[] RAW = {R.raw.ld_slam, R.raw.ld_pop, R.raw.ld_loop, R.raw.ld_open};
    private static final int SLAM = 0, POP = 1, LOOP = 2, OPEN = 3;
    private final int[] snd = new int[4];
    private SoundPool pool;
    private int beat, heard, slams, pops;
    private boolean looped, opened;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final int paper;
    private final boolean ltr;
    private final String[] lines;
    private final int said;
    private final Bitmap[] thing = new Bitmap[8], tile = new Bitmap[4];
    private Bitmap red, star, cream;
    /** الورق كلّو صورة جاهزة بقياس الشاشة، والقسمين كل واحد لحالو للفتحة: كل كادر نسخ بس، بلا تكبير. */
    private Bitmap back, upper, lower;
    private Typeface face;
    private Thread loop;
    private volatile boolean run;
    private volatile long playAt, openAt;

    // الشريط: من وين، لوين، من إيمتى، وقدّيش
    private float barA = .03f, barB = .03f;
    private long barT, barMs = 1;

    private float w, h, u;
    private boolean up;
    private int lineNo = -1;
    private StaticLayout line;
    private final TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    Loading(Context c, SharedPreferences keep) {
        super(c);
        ltr = keep.getBoolean("en", false);
        lines = ltr ? EN : AR;
        said = keep.getInt("line", 0);
        keep.edit().putInt("line", (said + 3) % lines.length).apply();
        paper = c.getColor(R.color.paper);
        setZOrderOnTop(true); // فوق اللعبة، وشفّاف وقت الورق بينفتح
        getHolder().setFormat(PixelFormat.TRANSLUCENT);
        getHolder().addCallback(this);
        setFocusable(false);
        bar(.1f, 700);
        if (keep.getBoolean("sound", true)) {
            pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            // من هلّق، مش مع أوّل خبطة: بتتحضّر عمهل، وعجهاز بطيء كانت أوّل خبطة تطلع ساكتة
            for (int i = 0; i < 4; i++) snd[i] = pool.load(c, RAW[i], 1);
        }
    }

    // ---------- الصوت ----------

    /** @return رقم الصوت الشغّال، أو 0 إذا ما في صوت أو بعدو ما تحضّر. */
    private synchronized int sound(int k, int times) {
        int id = pool == null || snd[k] == 0 ? 0 : pool.play(snd[k], 1, 1, 1, times, 1);
        if (id != 0) heard++;
        if (k == OPEN) android.util.Log.i("ShuFiMaFi", "loading sounds played: " + heard);
        return id;
    }

    /** التطبيق راح لورا أو خلصت الشاشة. */
    synchronized void quiet() {
        if (pool != null) pool.release();
        pool = null;
    }

    // ---------- شو بيقول التطبيق ----------

    /** @param pc شو نقرا من صفحة اللعبة، من 0 لـ100. */
    void progress(int pc) {
        if (openAt == 0) bar(.15f + .7f * pc / 100, 1600);
    }

    private synchronized void bar(float to, long ms) {
        if (to <= barB) return;
        long now = SystemClock.uptimeMillis();
        barA = barNow(now);
        barB = to;
        barT = now;
        barMs = Math.max(1, ms);
    }

    private synchronized float barNow(long now) {
        float t = 1 - part(now - barT, barMs);
        return barA + (barB - barA) * (1 - t * t);
    }

    /** اللعبة جاهزة: منخلّص الخبطات، ومنفتح الورق. */
    void open(Runnable end) {
        long now = SystemClock.uptimeMillis();
        long at = Math.max(now, playAt == 0 ? 0 : playAt + LAND) + 60;
        bar(1, at - now);
        openAt = at;
        ui.postDelayed(end, at - now + OPENING + 40);
    }

    // ---------- السطح والخيط ----------

    @Override
    public void surfaceCreated(SurfaceHolder s) {
    }

    @Override
    public void surfaceChanged(SurfaceHolder s, int format, int sw, int sh) {
        int vw = getWidth(), vh = getHeight();
        float k = Math.min(1, (float) (Build.VERSION.SDK_INT < 26 ? 960 : MOST) / Math.max(vw, vh));
        int fw = Math.round(vw * k), fh = Math.round(vh * k);
        if (sw != fw || sh != fh) { // بيرجع لهون بالقياس الجديد
            s.setFixedSize(fw, fh);
            return;
        }
        halt();
        w = sw;
        h = sh;
        up = h >= w; // التلفون واقف
        u = Math.min(h / 100, w / 80);
        back = upper = lower = null;
        lineNo = -1;
        run = true;
        loop = new Thread(this, "loading");
        loop.start();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder s) {
        halt();
    }

    private void halt() {
        run = false;
        Thread t = loop;
        loop = null;
        if (t == null) return;
        try {
            t.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        ui.postDelayed(this::quiet, 1600); // منترك آخر رنّة تكمّل
    }

    private Bitmap load(String n) {
        try (InputStream in = getContext().getAssets().open("game/img/clg/ld/" + n + ".webp")) {
            return BitmapFactory.decodeStream(in);
        } catch (IOException | OutOfMemoryError e) {
            return null;
        }
    }

    @Override
    public void run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
        if (red == null) {
            red = load("red");
            star = load("star");
            cream = load("cream");
            try {
                face = Typeface.createFromAsset(getContext().getAssets(), "ld/lalezar.ttf");
            } catch (RuntimeException ignored) {
                // خطّ الجهاز
            }
        }
        int most = 0, frames = 0;
        long last = 0, when = 0;
        while (run) {
            long now = SystemClock.uptimeMillis();
            long got = now, drew = now;
            Canvas c = null;
            SurfaceHolder s = getHolder();
            try {
                c = s.lockCanvas();
                got = drew = SystemClock.uptimeMillis();
                if (c != null) draw(c, now);
                drew = SystemClock.uptimeMillis();
            } catch (IllegalStateException | IllegalArgumentException e) {
                run = false; // السطح راح
            } finally {
                if (c != null) s.unlockCanvasAndPost(c);
            }
            long done = SystemClock.uptimeMillis();
            if (done - now > 250) {
                android.util.Log.i("ShuFiMaFi", "loading slow frame at " + (now - playAt) + ": wait "
                        + (got - now) + ", draw " + (drew - got) + ", show " + (done - drew) + " ms");
            }
            if (last != 0 && now - last > most) {
                most = (int) (now - last);
                when = last - playAt;
            }
            if (last != 0) frames++;
            last = playAt == 0 ? 0 : now;
            if (openAt != 0 && now > openAt + OPENING) {
                android.util.Log.i("ShuFiMaFi", "loading longest frame: " + most + " ms, "
                        + when + " ms after the start, average "
                        + (now - playAt) / Math.max(1, frames) + " ms");
                return;
            }
            if (playAt == 0) more();
            long took = SystemClock.uptimeMillis() - now;
            // بين غرض وغرض ما في شي عم يركض: منرسم أقلّ، ومنترك المعالج للعبة تخلّص
            long t = now - playAt - LAND, room = openAt == 0 && playAt != 0 && t > 0 && t % 1150 > 560 ? 40 : 8;
            if (took < room) SystemClock.sleep(room - took);
        }
    }

    /** الورق صار عالشاشة: منجيب الكلمات، والأغراض على جنب. */
    private void more() {
        for (int i = 0; i < 4; i++) if (tile[i] == null) tile[i] = load("t" + (i + 1));
        new Thread(() -> {
            for (int i = 0; i < 8 && openAt == 0; i++) thing[i] = load("o" + (i + 1));
        }).start();
        playAt = SystemClock.uptimeMillis();
    }

    // ---------- الرسم: كل شي من الساعة ----------

    private static float part(long t, long ms) {
        return t <= 0 ? 0 : t >= ms ? 1 : (float) t / ms;
    }

    private static float over(float t, float much) {
        t -= 1;
        return t * t * ((much + 1) * t + much) + 1;
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private void put(Canvas c, Bitmap b, float x, float y, float size, float turn, float alpha) {
        if (b == null || alpha <= 0 || size <= 0) return;
        c.save();
        c.translate(x, y);
        c.rotate(turn);
        r.set(-size / 2, -size / 2, size / 2, size / 2);
        pic.setAlpha(Math.round(255 * Math.min(1, alpha)));
        c.drawBitmap(b, null, r, pic);
        c.restore();
    }

    /** الورق الأحمر والنجمة. */
    private void top(Canvas c) {
        pic.setAlpha(255);
        if (red != null) {
            float k = Math.max(w / red.getWidth(), h / red.getHeight());
            float a = red.getWidth() * k / 2, b = red.getHeight() * k / 2;
            r.set(w / 2 - a, h / 2 - b, w / 2 + a, h / 2 + b);
            c.drawBitmap(red, null, r, pic);
        }
        put(c, star, w / 2, middle(), 150 * u, 0, 1);
    }

    /** الورق الفاتح تحت. */
    private void bottom(Canvas c) {
        float m = 3 * u, cw = Math.max(1.04f * w, 1.37f * h), ct = (up ? .5f : .57f) * h;
        fill.setColor(CREAM);
        c.drawRect(-m, (up ? .6f : .68f) * h, w + m, h + m, fill);
        pic.setAlpha(255);
        r.set((w - cw) / 2, ct, (w + cw) / 2, ct + cw * 7 / 16);
        if (cream != null) c.drawBitmap(cream, null, r, pic);
    }

    private Bitmap sheet() {
        Bitmap b = Bitmap.createBitmap((int) w, (int) h, Bitmap.Config.ARGB_8888);
        b.setDensity(Bitmap.DENSITY_NONE);
        return b;
    }

    private float middle() {
        return (up ? .35f : .41f) * h;
    }

    private void draw(Canvas c, long now) {
        final long at = openAt;
        final float go = at == 0 ? 0 : (float) Math.pow(part(now - at, OPENING - 30), 3.2);
        final boolean leaving = at != 0 && now >= at;
        if (leaving) {
            if (!opened) {
                opened = true;
                synchronized (this) {
                    if (pool != null && beat != 0) pool.stop(beat);
                }
                sound(OPEN, 0);
            }
            c.drawColor(0, PorterDuff.Mode.CLEAR);
            c.save();
            c.translate(0, -1.2f * h * go);
            c.clipRect(0, 0, w, h);
            if (upper != null) {
                c.drawBitmap(upper, 0, 0, null);
            } else {
                c.drawColor(paper);
                top(c);
            }
            c.restore();
            c.save();
            c.translate(0, .6f * h * go);
            if (lower != null) c.drawBitmap(lower, 0, 0, null);
            else bottom(c);
            c.restore();
        } else {
            if (back == null) {
                try {
                    upper = sheet();
                    Canvas b = new Canvas(upper);
                    b.drawColor(paper);
                    top(b);
                    lower = sheet();
                    bottom(new Canvas(lower));
                    back = sheet();
                    b = new Canvas(back);
                    b.drawBitmap(upper, 0, 0, null);
                    b.drawBitmap(lower, 0, 0, null);
                    upper.setHasAlpha(false);
                    back.setHasAlpha(false);
                } catch (OutOfMemoryError e) {
                    back = upper = lower = null;
                }
            }
            if (back != null) {
                c.drawBitmap(back, 0, 0, null);
            } else {
                c.drawColor(paper);
                top(c);
                bottom(c);
            }
        }
        c.save();
        c.translate(0, .6f * h * go);
        drawBar(c, now);
        c.restore();
        if (playAt == 0) return;
        final long t = now - playAt;
        c.save();
        c.translate(0, .6f * h * go);
        drawLine(c, t);
        c.restore();
        drawThings(c, t, leaving ? 1 - part(now - at, 180) : 1);
        drawTiles(c, t, leaving ? part(now - at, 280) : 0);
        if (!looped && t >= LAND + 50 && !leaving) {
            looped = true;
            beat = sound(LOOP, -1);
        }
    }

    private void drawTiles(Canvas c, long t, float out) {
        // خبطة صغيرة بكل الكلمات وقت توصل وحدة
        float bump = 0;
        for (int i = 0; i < 4; i++) {
            long b = t - FIRST - i * STEP - 360;
            if (b >= 0 && b < 110) bump = 1.1f * u * (1 - b / 110f);
        }
        // موجة صغيرة عالكلمات كل كم ثانية
        long wave = t < 2600 ? -1 : (t - 2600) % 3600;
        for (int i = 0; i < 4; i++) {
            long f = t - FIRST - i * STEP;
            if (f <= 0) return;
            if (slams == i && f >= 130) {
                slams++;
                sound(SLAM, 0);
            }
            float[] p = TILE[i];
            float k = (float) Math.pow(part(f, FLY), 1.6);
            float a = Math.min(1, k / .72f), z = k < .72f ? 0 : (k - .72f) / .28f;
            float x = w / 2 + p[0] * u + p[2] * w * (1 - a);
            float y = middle() + p[1] * u + p[3] * h * (1 - a) + bump;
            float turn = p[4] * (1 - a), size = z == 0 ? mix(1.9f, .9f, a) : mix(.9f, 1, z);
            long v = wave < 0 ? -1 : wave - i * 150;
            if (v >= 0 && v < 410) {
                float q = v < 150 ? (float) (.5 - Math.cos(Math.PI * v / 150) / 2)
                        : 1 - over((v - 150) / 260f, 3);
                y -= 2.4f * u * q;
                turn -= 3 * q;
            }
            put(c, tile[i], x, y, 36.6f * u * size * (1 + .25f * out), turn,
                    Math.min(1, k / .35f) * (1 - out));
        }
    }

    /** شي من الألعاب بيطلع، مرّة عاليسار ومرّة عاليمين. */
    private void drawThings(Canvas c, long t, float alpha) {
        if (t < LAND) return;
        final int gap = 1150, n = (int) ((t - LAND) / gap);
        for (int j = Math.max(0, n - 1); j <= n; j++) {
            if (up && j < n) continue; // بالطول في محلّ واحد
            long e = t - LAND - (long) j * gap;
            boolean left = up || j % 2 == 0;
            float x = up ? w / 2 : left ? w / 4 - 16 * u : w * 3 / 4 + 16 * u;
            float y = up ? .665f * h : .4f * h, s = up ? Math.min(32 * u, .175f * h) : 38 * u;
            int before = j - (up ? 1 : 2);
            if (e < 160) {
                float q = 1 - e / 160f;
                if (before >= 0) put(c, thing[before % 8], x, y, s * mix(.7f, 1, q), -2, alpha * q);
                continue;
            }
            if (j >= pops && thing[j % 8] != null) {
                pops = j + 1;
                sound(POP, 0);
            }
            float q = part(e - 160, 360), o = over(q, 2.4f);
            put(c, thing[j % 8], x, y, s * mix(.5f, 1, o), mix(-14, -2, o), alpha * q * 2);
        }
    }

    private void drawLine(Canvas c, long t) {
        t -= 300;
        if (t < 0) return;
        final int gap = 2700;
        int k = (int) (t / gap);
        long e = t % gap;
        float a = 1, dy = 0;
        if (e < 180) { // يلّي قبل بيروح
            if (k == 0) return;
            k--;
            a = 1 - e / 180f;
            dy = -1.5f * u * (1 - a);
        } else if (e < 420) {
            a = (e - 180) / 240f;
            dy = 2 * u * (1 - a) * (1 - a);
        }
        if (k != lineNo) {
            lineNo = k;
            ink.setColor(INK);
            ink.setTextSize((up ? 6.4f : 5.6f) * u);
            if (face != null) ink.setTypeface(face);
            // النقط التلاتة بهالخطّ بتطلع نقطة وحدة
            String s = lines[(said + k) % lines.length].replace("…", "...");
            line = StaticLayout.Builder.obtain(s, 0, s.length(), ink, Math.round(.92f * w))
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).build();
        }
        ink.setAlpha(Math.round(255 * a));
        c.save();
        c.translate(.04f * w, .785f * h + 5 * u + dy);
        line.draw(c);
        c.restore();
    }

    /** الشريط: بنّي وبيتعبّى دهبي، من اليمين بالعربي. */
    private void drawBar(Canvas c, long now) {
        float bw = 52 * u, bh = 2.8f * u, g = bh * .18f, in = (bw - 2 * g) * barNow(now);
        c.save();
        c.translate(w / 2 - 26 * u, .785f * h);
        c.rotate(-.6f, bw / 2, bh / 2);
        fill.setColor(0xFF40220F);
        r.set(0, 0, bw, bh);
        c.drawRoundRect(r, g, g, fill);
        fill.setColor(0xFFE0A93B);
        r.set(ltr ? g : bw - g - in, g, ltr ? g + in : bw - g, bh - g);
        c.drawRect(r, fill);
        c.restore();
    }
}
