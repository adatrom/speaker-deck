package hub.deck;

import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import java.util.Calendar;

/** Big analog clock on the right, current song on the left, theme button in its usual corner. A touch anywhere else leaves. */
class IdleView extends View {
    static final float CX = 726, CY = 300, LEFT = 44, WIDE = 380;
    final App app = App.me;
    final Window window; final Runnable leave;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    int theme, touch; int[] col;            // touch: 0 none, 1 theme button, 2 elsewhere
    Bitmap back, dial, sprites;
    final Rect src = new Rect(); final RectF dst = new RectF();
    StaticLayout title, artist; String made = null; Bitmap round, roundOf;
    float u = 1, ox, oy;

    final Runnable tick = new Runnable() { public void run() {
        App.dim(window, true);
        invalidate();
        long ms = System.currentTimeMillis() % 1000;
        postDelayed(this, ms < 160 ? 20 : 1001 - ms);   // short glide on each tick, then rest until the next second
    } };

    IdleView(Context c, Window w, Runnable l) { super(c); window = w; leave = l; load(); }
    void load() {
        theme = app.theme(); col = App.COLORS[theme]; made = null; roundOf = null;
        String t = "t" + (theme + 1);
        back = app.picture(t + "c"); dial = app.picture(t + "f"); sprites = app.picture(t + "s");
        invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        boolean on = App.onTheme((e.getX() - ox) / u, (e.getY() - oy) / u);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: touch = on ? 1 : 2; break;
            case MotionEvent.ACTION_MOVE: if (touch == 1 && !on) touch = 0; break;
            case MotionEvent.ACTION_CANCEL: touch = 0; break;
            case MotionEvent.ACTION_UP:
                int t = touch; touch = 0;
                if (t == 1) { app.nextTheme(); load(); } else if (t == 2) leave.run();
        }
        invalidate();
        return true;
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow(); App.fullScreen(this);
        app.onChange = new Runnable() { public void run() { postInvalidate(); } };
        post(tick);
    }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); app.onChange = null; removeCallbacks(tick); }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        u = Math.min(w / 1024f, h / 600f); ox = (w - 1024 * u) / 2; oy = (h - 600 * u) / 2;
    }

    StaticLayout text(String s, float size, String font, int color, int lines) {
        TextPaint t = new TextPaint(Paint.ANTI_ALIAS_FLAG); t.setTextSize(size); t.setColor(color); t.setTypeface(Typeface.create(font, Typeface.NORMAL));
        int w = (int) WIDE - (theme == Deck.MANGA ? 36 : 0);
        return StaticLayout.Builder.obtain(s, 0, s.length(), t, w).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build();
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(Color.BLACK);
        c.translate(ox, oy); c.scale(u, u);
        c.drawBitmap(back, 0, 0, p);
        Calendar n = Calendar.getInstance();
        int min = n.get(Calendar.MINUTE);
        c.translate((min % 5 - 2) * 1.5f, (min / 5 % 5 - 2) * 1.5f);  // drift a little so nothing burns in
        App.themeButton(c, sprites, touch == 1, p);
        boolean song = app.track.length() > 0;
        float cx = song || theme == 5 || theme == Deck.MANGA ? CX : 512;   // no song: clock in the middle, unless the artwork is drawn around it
        src.set(0, 0, 540, 540); dst.set(cx - 270, CY - 270, cx + 270, CY + 270); c.drawBitmap(dial, src, dst, p);
        float ms = n.get(Calendar.MILLISECOND), s = n.get(Calendar.SECOND), g = Math.min(1, ms / 150f);
        s = s - 1 + g * (2 - g) ;
        float m = min + n.get(Calendar.SECOND) / 60f, h = n.get(Calendar.HOUR) + m / 60;
        hand(c, cx, 0, h * 30); hand(c, cx, 1, m * 6); hand(c, cx, 2, s * 6);
        if (song) song(c);
    }
    void hand(Canvas c, float cx, int i, float deg) {
        c.save(); c.translate(cx, CY); c.rotate(deg);
        src.set(565 + i * 100, 60, 655 + i * 100, 370); dst.set(-45, -240, 45, 70); c.drawBitmap(dial, src, dst, p);
        c.restore();
    }

    void song(Canvas c) {
        String key = app.track + "\n" + app.artist;
        if (!key.equals(made)) {
            made = key;
            title = text(app.track, 42, theme == 0 ? "sans-serif-light" : theme == Deck.MANGA ? "sans-serif-black" : "sans-serif-medium", col[0], 2);
            artist = text(app.artist, 26, "sans-serif", col[1], 1);
        }
        boolean art = app.art() && app.cover != null, manga = theme == Deck.MANGA;
        float pad = manga ? 18 : 0, size = 300, th = title.getHeight() + 8 + artist.getHeight() + 34;
        float y = 300 - ((art ? size + 24 : 0) + th + 2 * pad) / 2;
        if (art) {
            if (roundOf != app.cover) { roundOf = app.cover; round = rounded(app.cover, (int) size, theme == 5 || manga ? 0 : col[6] * .8f); }
            if (manga) { p.setColor(0xFF0A0A0A); c.drawRect(LEFT - 6, y - 6, LEFT + size + 14, y + size + 14, p); p.setColor(Color.WHITE); c.drawRect(LEFT, y, LEFT + size, y + size, p); }
            p.setColor(Color.WHITE); p.setAlpha(app.playing ? 255 : 130); c.drawBitmap(round, LEFT, y, p); p.setAlpha(255);
            y += size + 24;
        }
        if (manga) {  // caption box, like the clock on the main screen
            p.setColor(0xFF0A0A0A); c.drawRect(LEFT - 6, y - 6, LEFT + WIDE + 14, y + th + 2 * pad + 14, p);
            p.setColor(Color.WHITE); c.drawRect(LEFT, y, LEFT + WIDE, y + th + 2 * pad, p); y += pad;
        }
        float x = LEFT + pad;
        c.save(); c.translate(x, y); title.draw(c); c.translate(0, title.getHeight() + 8); artist.draw(c); c.restore();
        y += th - 6;
        float w = WIDE - 2 * pad, r = theme == 5 || manga ? 0 : 3;
        if (app.playing && app.length > 0) {
            p.setColor(col[0] & 0xFFFFFF | 0x33000000); c.drawRoundRect(x, y - 6, x + w, y, r, r, p);
            p.setColor(col[2]); c.drawRoundRect(x, y - 6, x + w * app.now() / app.length, y, r, r, p);
        } else if (!app.playing) { p.setColor(col[1]); c.drawRect(x, y - 16, x + 5, y, p); c.drawRect(x + 10, y - 16, x + 15, y, p); }
    }
    static Bitmap rounded(Bitmap b, int size, float r) {
        Bitmap o = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        BitmapShader s = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix m = new Matrix(); float k = size / (float) Math.min(b.getWidth(), b.getHeight()); m.setScale(k, k); s.setLocalMatrix(m); q.setShader(s);
        new Canvas(o).drawRoundRect(0, 0, size, size, r, r, q);
        return o;
    }
}
