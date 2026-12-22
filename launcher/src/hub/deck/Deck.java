package hub.deck;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.graphics.*;
import android.media.AudioManager;
import android.os.*;
import android.view.*;

public class Deck extends Activity {
    static final String SPOTIFY = "com.spotify.music";
    AudioManager audio;
    DeckView view;
    final Handler handler = new Handler();
    final Runnable tick = new Runnable() { public void run() { view.sync(); view.invalidate(); App.dim(getWindow(), false); idle(); handler.postDelayed(this, 1000); } };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        back();
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        view = new DeckView(this);
        setContentView(view);
        if (!App.me.prefs.getBoolean("welcome", false)) {   // first start: show the setup page, unless all is set up already
            if (App.me.isHome() && App.me.canLock() && App.me.clockEverywhere()) App.me.prefs.edit().putBoolean("welcome", true).apply();
            else startActivity(new Intent(this, Prefs.class).putExtra("setup", true));
        }
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); back(); }
    /** opened again after Exit: be the home page again, if it was before */
    void back() {
        if (!App.me.out()) return;
        App.me.homeEntry(true); App.me.applyIdle();
        if (App.me.prefs.getBoolean("washome", false) && !App.me.isHome()) startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    /** Without the screen saver set up, this page starts the clock by itself, so it works right after installing. */
    long touched; int count;
    void idle() {
        if (count++ % 5 != 0) return;
        boolean own = App.me.idle() > 0 && !App.me.clockEverywhere() && App.me.charging();
        if (own) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (own && SystemClock.uptimeMillis() - touched >= App.me.idle() * 60000L) press(CLOCK_KEY);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) { touched = SystemClock.uptimeMillis(); return super.dispatchTouchEvent(e); }
    @Override protected void onResume() { super.onResume(); touched = SystemClock.uptimeMillis(); count = 0; view.sync(); handler.post(tick); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacksAndMessages(null); }
    @Override public void onBackPressed() {}
    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) App.fullScreen(view);
    }

    static void openSpotify(Activity a) {
        Intent i = a.getPackageManager().getLaunchIntentForPackage(SPOTIFY);
        if (i != null) a.startActivity(i);
        else App.open(a, new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=" + SPOTIFY)), new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.spotify.com/download/android/")));
    }
    void media(int code) {
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }
    void press(int key) {
        switch (key) {
            case THEME_KEY: App.me.nextTheme(); view.sync(); break;
            case CLOCK_KEY: startActivity(new Intent(this, Preview.class)); overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out); break;
            case 0: openSpotify(this); break;
            case 1: startActivity(new Intent(this, Prefs.class)); break;
            case 2:
                DevicePolicyManager d = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
                if (App.me.canLock()) d.lockNow(); else App.open(this, App.me.askLock());
                break;
            case 3: media(KeyEvent.KEYCODE_MEDIA_PREVIOUS); break;
            case 4: media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); break;
            case 5: media(KeyEvent.KEYCODE_MEDIA_NEXT); break;
        }
    }

    // One theme = three pictures made by render-art.ps1 on a 1024x600 page:
    // a = idle with volume 0, b = everything pressed with volume full, s = clock digits and slider knob.
    static final int THEMES = 8;
    //                             keys: left top right bottom, gap x/y | clock: left top digit colon | volume: x0 x1 y
    static final float[][] LAYOUT = {
        {44, 124, 980, 560, 36, 32,   44, 28, 34.9f, 14.3f,   426, 770, 60}, // blackout
        {44, 112, 980, 570,  0, 36,   44, 28, 34.9f, 14.4f,   426, 770, 60}, // chrome
        {44, 124, 980, 560, 36, 32,   44, 28, 39.3f, 17.1f,   370, 770, 60}, // liquid glass
        {44, 124, 980, 560, 36, 32,   44, 28, 34.9f, 14.4f,   426, 770, 60}, // red room
        {44, 124, 980, 560, 36, 32,   44, 28, 39.1f, 16.0f,   426, 770, 60}, // morning
        {44, 124, 980, 560, 36, 32,   44, 22, 42.0f, 21.1f,   426, 770, 60}, // bauhaus
        {352, 124, 980, 560, 32, 32,  44, 22, 41.6f, 17.3f,   426, 770, 60}, // hi-fi
        {468, 130, 992, 568, 40, 40,   0, 39, 36.3f, 20.6f,   587, 765, 60}, // manga
    };
    static final int GLASS = 2, MANGA = 7, THEME_KEY = 6, CLOCK_KEY = 7;

    class DeckView extends View {
        final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        final RectF[] keys = new RectF[6];
        final RectF dst = new RectF();
        final Rect src = new Rect();
        Bitmap idle, pressed, sprites;
        float[] l;
        float u = 1, ox, oy;
        int theme, down = -1;
        boolean sliding;

        DeckView(Context c) { super(c); load(App.me.theme()); }
        /** the theme can also be changed on the clock and settings pages */
        void sync() { if (theme != App.me.theme()) load(App.me.theme()); }

        void load(int t) {
            theme = t; l = LAYOUT[theme];
            String n = "t" + (theme + 1);
            idle = App.me.picture(n + "a"); pressed = App.me.picture(n + "b"); sprites = App.me.picture(n + "s");
            float w = (l[2] - l[0] - 2 * l[4]) / 3, h = (l[3] - l[1] - l[5]) / 2;
            for (int i = 0; i < 6; i++) {
                float x = l[0] + (i % 3) * (w + l[4]), y = l[1] + (i / 3) * (h + l[5]);
                keys[i] = new RectF(x, y, x + w, y + h);
            }
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            u = Math.min(w / 1024f, h / 600f); ox = (w - 1024 * u) / 2; oy = (h - 600 * u) / 2;
        }

        float volume() { return audio.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC); }

        // copies one part of the "pressed" picture over the idle one
        void patch(Canvas c, float x0, float y0, float x1, float y1) {
            c.save(); c.clipRect(x0, y0, x1, y1); c.drawBitmap(pressed, 0, 0, p); c.restore();
        }

        @Override protected void onDraw(Canvas c) {
            c.drawColor(Color.BLACK);
            c.translate(ox, oy); c.scale(u, u);
            c.drawBitmap(idle, 0, 0, p);
            if (down >= THEME_KEY) { int x = down == THEME_KEY ? App.TX : App.CX; patch(c, x - 48, App.TY - 48, x + 48, App.TY + 48); }
            else if (down >= 0) { RectF k = keys[down]; patch(c, k.left - l[4] / 2, Math.max(k.top - l[5] / 2, App.TY + 40), k.right + l[4] / 2, k.bottom + l[5] / 2); }
            float kx = l[10] + volume() * (l[11] - l[10]);
            patch(c, l[10] - 1, l[12] - 30, kx, l[12] + 30);
            if (theme != GLASS) { src.set(0, 120, 96, 216); dst.set(kx - 48, l[12] - 48, kx + 48, l[12] + 48); c.drawBitmap(sprites, src, dst, p); }
            clock(c);
        }

        void clock(Canvas c) {
            java.util.Calendar n = java.util.Calendar.getInstance();
            int h = n.get(java.util.Calendar.HOUR_OF_DAY), m = n.get(java.util.Calendar.MINUTE);
            boolean full = android.text.format.DateFormat.is24HourFormat(getContext());
            if (!full) h = h % 12 == 0 ? 12 : h % 12;
            String t = (full && h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
            float x = l[6];
            c.save();
            if (theme == MANGA) { c.rotate(-2, 132, 67); x = 132 - ((t.length() - 1) * l[8] + l[9]) / 2; } // centred in the caption box
            for (int i = 0; i < t.length(); i++) {
                int g = t.charAt(i) == ':' ? 10 : t.charAt(i) - '0';
                float w = g == 10 ? l[9] : l[8], cx = x + w / 2;
                src.set(g * 92, 0, g * 92 + 92, 112); dst.set(cx - 46, l[7] - 16, cx + 46, l[7] + 96);
                c.drawBitmap(sprites, src, dst, p);
                x += w;
            }
            c.restore();
        }

        void setVol(float x) {
            float f = Math.max(0, Math.min(1, (x - l[10]) / (l[11] - l[10])));
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(f * audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), 0);
        }
        int hit(float x, float y) {
            if (App.onTheme(x, y)) return THEME_KEY;
            if (Math.abs(x - App.CX) < 48 && y < App.TY + 48) return CLOCK_KEY;
            for (int i = 0; i < 6; i++) if (keys[i].contains(x, y)) return i;
            return -1;
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = (e.getX() - ox) / u, y = (e.getY() - oy) / u;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down = hit(x, y);
                    sliding = down < 0 && Math.abs(y - l[12]) < 44 && x > l[10] - 70 && x < l[11] + 30;
                    if (sliding) setVol(x);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (sliding) setVol(x); else if (down >= 0 && hit(x, y) != down) down = -1;
                    break;
                case MotionEvent.ACTION_UP:
                    int k = down; down = -1; sliding = false;
                    if (k >= 0) press(k);
                    break;
                case MotionEvent.ACTION_CANCEL: down = -1; sliding = false;
            }
            invalidate();
            return true;
        }
    }
}
