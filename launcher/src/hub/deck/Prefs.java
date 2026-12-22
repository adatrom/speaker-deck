package hub.deck;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import java.util.*;

/** The launcher's settings page, opened by the Settings button. With "setup" it shows the setup steps instead. */
public class Prefs extends Activity {
    final App app = App.me;
    Page page; boolean setup;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); setup = getIntent().getBooleanExtra("setup", false); page = new Page(this); setContentView(page); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) App.fullScreen(page); }
    @Override protected void onResume() { super.onResume(); App.dim(getWindow(), false); app.applyIdle(); page.invalidate(); }

    class Page extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int theme; int[] col; Bitmap back, sprites;
        final List<RectF> spots = new ArrayList<>(); final List<Runnable> acts = new ArrayList<>();
        final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL), plain = Typeface.create("sans-serif", Typeface.NORMAL);
        float u = 1, ox, oy; int down = -1; boolean sliding;
        static final float S0 = 290, S1 = 716;   // brightness slider
        static final int THEME = 999;   // "down" value for the theme button
        Page(Context c) { super(c); load(); }
        void load() { theme = app.theme(); col = App.COLORS[theme]; back = app.picture("t" + (theme + 1) + "c"); sprites = app.picture("t" + (theme + 1) + "s"); }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { u = Math.min(w / 1024f, h / 600f); ox = (w - 1024 * u) / 2; oy = (h - 600 * u) / 2; }

        void text(Canvas c, String s, float x, float y, float size, int color, Typeface f, Paint.Align a) {
            p.setTextSize(size); p.setColor(color); p.setTypeface(f); p.setTextAlign(a); c.drawText(s, x, y, p);
        }
        /** a tappable pill; returns its left edge so pills can be laid out right to left */
        float pill(Canvas c, String s, float right, float y, float w, boolean on, Runnable act) { return pill(c, s, right, y, w, on ? col[2] : col[4], on ? col[5] : col[0], act); }
        float pill(Canvas c, String s, float right, float y, float w, int color, int ink, Runnable act) {
            RectF r = new RectF(right - w, y - 26, right, y + 26); float q = Math.min(26, col[6]);
            boolean hit = down == spots.size();
            p.setColor(color); if (hit) p.setAlpha(p.getAlpha() / 2);
            c.drawRoundRect(r, q, q, p); p.setAlpha(255);
            text(c, s, r.centerX(), y + 8, 22, ink, medium, Paint.Align.CENTER);
            spots.add(r); acts.add(act);
            return r.left - 10;
        }
        void row(Canvas c, String s, String sub, float y) {
            text(c, s, 52, y - 2, 25, col[0], medium, Paint.Align.LEFT); text(c, sub, 52, y + 23, 17, col[1], plain, Paint.Align.LEFT);
        }
        Runnable put(final String k, final int v) { return new Runnable() { public void run() {
            app.prefs.edit().putInt(k, v).apply();
            if (k.equals("idle") && !app.applyIdle() && app.isSaver()) App.open(Prefs.this, app.askWrite());
        } }; }
        Runnable flip(final String k, final boolean v) { return new Runnable() { public void run() { app.prefs.edit().putBoolean(k, v).apply(); } }; }
        Runnable go(final Intent i) { return new Runnable() { public void run() { startActivity(i); } }; }
        String hour(int h) { return android.text.format.DateFormat.is24HourFormat(getContext()) ? (h < 10 ? "0" : "") + h + ":00" : (h % 12 == 0 ? 12 : h % 12) + (h < 12 ? " AM" : " PM"); }

        @Override protected void onDraw(Canvas c) {
            c.drawColor(Color.BLACK); c.translate(ox, oy); c.scale(u, u); c.drawBitmap(back, 0, 0, p);
            spots.clear(); acts.clear();
            float q = col[6];
            if (theme == Deck.MANGA) { p.setColor(0xFF0A0A0A); c.drawRect(18, 2, 1014, 600, p); }
            p.setColor(col[3]); c.drawRoundRect(24, 8, 1000, 586, q, q, p);
            App.themeButton(c, sprites, down == THEME, p);
            if (setup) { setup(c); return; }
            text(c, "Settings", 52, 72, 36, col[0], medium, Paint.Align.LEFT);
            light(c);
            pill(c, "Done", 880, 60, 110, true, new Runnable() { public void run() { finish(); } });
            float R = 980, x = R; int y = 144;
            row(c, "Idle clock", "After no touch for", y);
            for (int i = App.IDLE.length - 1; i >= 0; i--) x = pill(c, i == 0 ? "Off" : App.IDLE[i] + " min", x, y, 94, app.idle() == App.IDLE[i], put("idle", App.IDLE[i]));
            y += 76; row(c, "Album cover", "Next to the clock", y);
            x = pill(c, "On", R, y, 94, app.art(), flip("art", true)); pill(c, "Off", x, y, 94, !app.art(), flip("art", false));
            y += 76; row(c, "Night dimming", "Darker screen at night", y);
            x = pill(c, "On", R, y, 94, app.night(), flip("night", true)); pill(c, "Off", x, y, 94, !app.night(), flip("night", false));
            y += 76; boolean n = app.night();
            if (!n) c.saveLayerAlpha(24, y - 40, 1000, y + 116, 90);
            row(c, "Night hours", "From and until", y);
            x = hours(c, "until", app.until(), R, y); text(c, "–", x - 6, y + 8, 24, col[1], plain, Paint.Align.CENTER); hours(c, "from", app.from(), x - 22, y);
            y += 76; row(c, "Night brightness", "How dark it gets", y);
            x = pill(c, "Medium", R, y, 126, app.level() == 2, put("level", 2)); x = pill(c, "Low", x, y, 126, app.level() == 1, put("level", 1)); pill(c, "Very low", x, y, 126, app.level() == 0, put("level", 0));
            if (!n) c.restore();
            y += 84;
            float w = 217; x = 52 + w;
            pill(c, "Show clock now", x, y, w, false, go(new Intent(Prefs.this, Preview.class))); x += w + 20;
            pill(c, "Tablet settings", x, y, w, false, ask(new Intent(Settings.ACTION_SETTINGS))); x += w + 20;
            pill(c, "Setup", x, y, w, false, go(new Intent(Prefs.this, Prefs.class).putExtra("setup", true)));
            pill(c, "Exit", R, y, w, App.POP[theme][0], App.POP[theme][1], new Runnable() { public void run() { app.exit(Prefs.this); } });
        }
        void light(Canvas c) {
            float y = 60, k = S0 + app.slider() * (S1 - S0), r = Math.min(5, col[6]);
            p.setColor(col[0]); c.drawCircle(252, y, 8, p); p.setStrokeWidth(3.5f); p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < 8; i++) { double d = i * Math.PI / 4; float s = (float) Math.sin(d), o = (float) Math.cos(d); c.drawLine(252 + s * 13, y + o * 13, 252 + s * 18, y + o * 18, p); }
            p.setColor(col[4]); c.drawRoundRect(S0, y - 5, S1, y + 5, r, r, p);
            p.setColor(col[2]); c.drawRoundRect(S0, y - 5, k, y + 5, r, r, p);
            if (theme == Deck.MANGA) c.drawRect(k - 9, y - 19, k + 9, y + 19, p); else c.drawCircle(k, y, sliding ? 19 : 16, p);
        }
        void slide(MotionEvent e) {
            if (app.slide(Math.max(0, Math.min(1, ((e.getX() - ox) / u - S0) / (S1 - S0))))) return;
            sliding = false; App.open(Prefs.this, app.askWrite());
        }
        void step(Canvas c, int n, String s, String sub, float y, boolean done, String todo, Runnable act) {
            text(c, String.valueOf(n), 66, y + 10, 34, done ? col[1] : col[2], medium, Paint.Align.CENTER);
            text(c, s, 104, y - 4, 27, col[0], medium, Paint.Align.LEFT); text(c, sub, 104, y + 24, 19, col[1], plain, Paint.Align.LEFT);
            pill(c, done ? "Ready" : todo, 980, y, 150, !done, act);
        }
        Runnable ask(final Intent... pages) { return new Runnable() { public void run() { App.open(Prefs.this, pages); } }; }
        void setup(Canvas c) {
            text(c, "Welcome! Four quick taps", 52, 72, 36, col[0], medium, Paint.Align.LEFT);
            boolean write = Settings.System.canWrite(getContext()), saver = app.isSaver(); int y = 164;
            step(c, 1, "Home screen", "Next page: tap \"Home app\", then pick Speaker Deck", y, app.isHome(), "Turn on",
                ask(new Intent(Settings.ACTION_HOME_SETTINGS), new Intent(Settings.ACTION_SETTINGS)));
            y += 92; step(c, 2, "Screen Off button", "Let the button turn the screen off", y, app.canLock(), "Turn on",
                app.canLock() ? ask(new Intent(Settings.ACTION_SECURITY_SETTINGS)) : ask(app.askLock()));
            y += 92; step(c, 3, "Clock over Spotify", !write ? "Part 1 of 2: allow it to set the waiting time" : !saver ? "Part 2 of 2: pick \"Speaker Deck clock\", start while charging" : "The clock also appears when Spotify is open", y, write && saver, "Turn on",
                !write ? ask(app.askWrite()) : ask(new Intent(Settings.ACTION_DREAM_SETTINGS), new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
            boolean s = app.hasSpotify(), song = app.track.length() > 0;
            y += 92; step(c, 4, "Spotify", !s ? "Install Spotify and log in" : song ? "Connected: the clock shows your song" : "Log in. For song and cover, turn on \"Device broadcast status\" in its settings", y, s && song, s ? "Open" : "Get it",
                new Runnable() { public void run() { Deck.openSpotify(Prefs.this); } });
            text(c, "You can skip any step and come back later: Settings, then Setup.", 52, 548, 19, col[1], plain, Paint.Align.LEFT);
            pill(c, "Start", 980, 542, 150, true, new Runnable() { public void run() { app.prefs.edit().putBoolean("welcome", true).apply(); finish(); } });
        }
        float hours(Canvas c, String k, int h, float right, float y) {
            float x = pill(c, "+", right, y, 54, false, put(k, (h + 1) % 24));
            text(c, hour(h), x - 45, y + 8, 23, col[0], medium, Paint.Align.CENTER);
            return pill(c, "–", x - 90, y, 54, false, put(k, (h + 23) % 24));
        }
        int hit(MotionEvent e) {
            float x = (e.getX() - ox) / u, y = (e.getY() - oy) / u;
            if (App.onTheme(x, y)) return THEME;
            for (int i = 0; i < spots.size(); i++) { RectF r = spots.get(i); if (x > r.left - 5 && x < r.right + 5 && y > r.top - 10 && y < r.bottom + 10) return i; }
            return -1;
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    float x = (e.getX() - ox) / u, y = (e.getY() - oy) / u;
                    sliding = !setup && y < 104 && x > S0 - 60 && x < S1 + 26; if (sliding) slide(e); else down = hit(e);
                    break;
                case MotionEvent.ACTION_MOVE: if (sliding) slide(e); else if (hit(e) != down) down = -1; break;
                case MotionEvent.ACTION_CANCEL: down = -1; sliding = false; break;
                case MotionEvent.ACTION_UP: int k = down; down = -1; sliding = false; if (k == THEME) { app.nextTheme(); load(); } else if (k >= 0) { acts.get(k).run(); App.dim(getWindow(), false); }
            }
            invalidate(); return true;
        }
    }
}
