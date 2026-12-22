package hub.deck;

import android.app.Application;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import java.io.*;
import java.net.*;
import java.util.Calendar;

/** Shared state: settings, night dimming, and what Spotify says it is playing. */
public class App extends Application {
    static App me;
    SharedPreferences prefs;
    // now playing, from Spotify's own "Device broadcast status" messages
    String track = "", artist = ""; volatile String id = "";
    boolean heard;                                                // Spotify has told us a song since the app started
    int length, position; long stamp; boolean playing;
    Bitmap cover; String coverId = "";
    final Handler main = new Handler(Looper.getMainLooper());

    @Override public void onCreate() {
        super.onCreate();
        me = this;
        prefs = getSharedPreferences("deck", MODE_PRIVATE);
        track = prefs.getString("track", ""); artist = prefs.getString("artist", ""); id = prefs.getString("id", "");
        loadCover();
        getContentResolver().registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, new android.database.ContentObserver(main) {
            @Override public void onChange(boolean self) { Window w = shown.get(); if (w != null) { dim(w, shownClock); w.getDecorView().invalidate(); } }
        });
        IntentFilter f = new IntentFilter("com.spotify.music.metadatachanged");
        f.addAction("com.spotify.music.playbackstatechanged");
        registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                String t = i.getStringExtra("track");
                if (t != null) {
                    String was = id;
                    track = t; artist = str(i.getStringExtra("artist")); id = str(i.getStringExtra("id")); heard = true;
                    if (!id.equals(was)) { position = 0; stamp = System.currentTimeMillis(); }   // a new song comes without a position
                    length = i.getIntExtra("length", 0);
                    prefs.edit().putString("track", track).putString("artist", artist).putString("id", id).apply();
                    loadCover();
                }
                if (i.hasExtra("playbackPosition")) { position = i.getIntExtra("playbackPosition", 0); stamp = System.currentTimeMillis(); }
                if (i.hasExtra("playing")) playing = i.getBooleanExtra("playing", false);
            }
        }, f);
    }
    static String str(String s) { return s == null ? "" : s; }
    /** The saved song can be an old one: do not show it while something plays that we have not heard about. */
    boolean song() { return track.length() > 0 && (heard || !((android.media.AudioManager) getSystemService(AUDIO_SERVICE)).isMusicActive()); }
    int now() { return playing ? (int) Math.min(length, position + System.currentTimeMillis() - stamp) : position; }

    /** Cover picture: asked from Spotify by song id, last one kept on disk so it also shows offline. */
    void loadCover() {
        final String want = id;
        if (want.equals(coverId) && cover != null) return;
        cover = null;
        if (!want.startsWith("spotify:")) return;
        new Thread() { public void run() { synchronized (App.class) {   // one at a time, so picture and id on disk belong together
            if (!want.equals(id)) return;                              // skipped already
            Bitmap b = null;
            File f = new File(getCacheDir(), "cover"), n = new File(getCacheDir(), "cover.id");
            try {
                if (n.exists() && new String(read(new FileInputStream(n))).equals(want)) b = BitmapFactory.decodeFile(f.getPath());
                if (b == null) {
                    String j = new String(read(open("https://open.spotify.com/oembed?url=" + URLEncoder.encode(want, "UTF-8"))), "UTF-8");
                    URL u = new URL(new org.json.JSONObject(j).getString("thumbnail_url"));
                    String h = u.getHost();
                    if (!u.getProtocol().equals("https") || !(h.endsWith(".scdn.co") || h.endsWith(".spotifycdn.com"))) return;
                    byte[] d = read(open(u.toString()));
                    b = BitmapFactory.decodeByteArray(d, 0, d.length);
                    if (b != null) { write(f, d); write(n, want.getBytes()); }
                }
            } catch (Exception e) { android.util.Log.w("Deck", "cover: " + e); }
            final Bitmap r = b;
            main.post(new Runnable() { public void run() { if (r != null && want.equals(id)) { cover = r; coverId = want; } } });
        } } }.start();
    }
    static InputStream open(String u) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(8000);
        return c.getInputStream();
    }
    static byte[] read(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > 2000000) throw new IOException("too big"); }
            return o.toByteArray();
        } finally { in.close(); }
    }
    static void write(File f, byte[] d) throws IOException { FileOutputStream o = new FileOutputStream(f); try { o.write(d); } finally { o.close(); } }

    // ---- settings
    static final int[] IDLE = {0, 1, 5, 15, 30, 50};               // minutes, 0 = off
    static final float[] NIGHT = {.55f, .72f, .86f};              // very low, low, medium: part of the way up the brightness slider
    static final float CLOCK = .86f;                               // the clock by day
    int idle() { return prefs.getInt("idle", 50); }
    boolean night() { return prefs.getBoolean("night", true); }
    int from() { return prefs.getInt("from", 22); }
    int until() { return prefs.getInt("until", 7); }
    int level() { return prefs.getInt("level", 1); }
    boolean art() { return prefs.getBoolean("art", true); }

    /** Android's own idle timer starts the clock, so it also appears over Spotify. Off = plain 5 minute screen timeout. */
    boolean applyIdle() {
        if (!Settings.System.canWrite(this)) return false;
        if (!prefs.contains("timeout")) prefs.edit().putInt("timeout", Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 60000)).apply();   // Exit puts it back
        return Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, (idle() == 0 ? 5 : idle()) * 60000);
    }
    boolean isNight() {
        return night() && nightAt(Calendar.getInstance().get(Calendar.HOUR_OF_DAY), from(), until());
    }
    static boolean nightAt(int h, int from, int until) { return from < until ? h >= from && h < until : from != until && (h >= from || h < until); }
    // ---- brightness: one value, the tablet's own. The slider here and the one in the pull-down bar are the same.
    static int system(String name, int other) { int i = android.content.res.Resources.getSystem().getIdentifier(name, "integer", "android"); return i == 0 ? other : android.content.res.Resources.getSystem().getInteger(i); }
    final int low = system("config_screenBrightnessSettingMinimum", 10), high = system("config_screenBrightnessSettingMaximum", 255);
    int light() { return Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128); }
    /** slider position 0..1, with the same curve as Android's own slider */
    float slider() { return slider(light(), low, high); }
    static float slider(int light, int low, int high) {
        double n = Math.max(0, Math.min(1, (light - low) / (double) (high - low))) * 12;
        return (float) Math.max(0, Math.min(1, n <= 1 ? Math.sqrt(n) * .5 : .17883277 * Math.log(n - .28466892) + .55991073));
    }
    boolean slide(float t) {
        if (!Settings.System.canWrite(this)) return false;
        Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        return Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, value(t, low, high));
    }
    static int value(float t, int low, int high) {
        double n = t <= .5 ? t * t * 4 : Math.exp((t - .55991073) / .17883277) + .28466892;
        return (int) Math.round(low + (high - low) * Math.min(1, n / 12));
    }
    static java.lang.ref.WeakReference<Window> shown = new java.lang.ref.WeakReference<>(null); static boolean shownClock;

    /** The tablet's own brightness, a part of it at night, and a bit less behind the clock. */
    static void dim(Window w, boolean clock) {
        if (shown.get() != w) shown = new java.lang.ref.WeakReference<>(w);
        shownClock = clock;
        float part = me.isNight() ? NIGHT[me.level()] : clock ? CLOCK : 1;
        float b = part == 1 ? -1 : value(me.slider() * part, me.low, me.high) / (float) me.high;
        WindowManager.LayoutParams p = w.getAttributes();
        if (p.screenBrightness == b) return;
        p.screenBrightness = b; w.setAttributes(p);
        View d = w.getDecorView();
        if (d.isAttachedToWindow()) w.getWindowManager().updateViewLayout(d, p);   // the idle clock window does not do this by itself
    }
    static void fullScreen(View v) {
        v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    Bitmap picture(String name) {
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false;
        return BitmapFactory.decodeResource(getResources(), getResources().getIdentifier(name, "drawable", getPackageName()), o);
    }
    void nextTheme() { prefs.edit().putInt("theme", (theme() + 1) % Deck.THEMES).apply(); }

    // The theme button has the same place on every page. Its picture is in the "s" art: normal, then pressed.
    static final int TX = 944, TY = 60, CX = 848;                  // theme button centre; the clock button sits left of it
    static boolean onTheme(float x, float y) { return Math.abs(x - TX) < 48 && Math.abs(y - TY) < 60 || x > TX && y < TY; }
    static void themeButton(Canvas c, Bitmap sprites, boolean down, Paint p) {
        int x = down ? 264 : 136; p.setAlpha(255);
        c.drawBitmap(sprites, new Rect(x, 120, x + 128, 248), new RectF(TX - 64, TY - 64, TX + 64, TY + 64), p);
    }
    // ---- what is set up already (see the setup page in Prefs)
    boolean isHome() {
        android.content.pm.ResolveInfo r = getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && getPackageName().equals(r.activityInfo.packageName);
    }
    ComponentName admin() { return new ComponentName(this, Admin.class); }
    boolean canLock() { return ((android.app.admin.DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE)).isAdminActive(admin()); }
    /** our clock is the tablet's screen saver, so it can also appear over Spotify */
    boolean isSaver() {
        String s = secure("screensaver_components");
        return s != null && s.startsWith(getPackageName() + "/") && "1".equals(secure("screensaver_enabled")) && "1".equals(secure("screensaver_activate_on_sleep"));
    }
    String secure(String k) { try { return Settings.Secure.getString(getContentResolver(), k); } catch (Exception e) { return null; } }
    boolean clockEverywhere() { return isSaver() && Settings.System.canWrite(this); }
    boolean hasSpotify() { return getPackageManager().getLaunchIntentForPackage(Deck.SPOTIFY) != null; }
    boolean charging() {
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }
    Intent askLock() {
        return new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin())
            .putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION, "This only lets the Screen Off button turn the screen off.");
    }
    Intent askWrite() { return new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + getPackageName())); }
    /** opens the first page this tablet has; old tablets do not have all of them */
    static void open(android.app.Activity a, Intent... pages) {
        for (Intent i : pages) try { a.startActivity(i); return; } catch (Exception e) { }
        android.widget.Toast.makeText(a, "This tablet does not have that page", android.widget.Toast.LENGTH_LONG).show();
    }

    // ---- Exit: the home page is a separate entry (.Home) that can be switched off, so the tablet is normal until Speaker Deck is opened again
    ComponentName homeEntry() { return new ComponentName(this, "hub.deck.Home"); }
    boolean out() { return getPackageManager().getComponentEnabledSetting(homeEntry()) == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED; }
    void homeEntry(boolean on) {
        getPackageManager().setComponentEnabledSetting(homeEntry(), on ? android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            : android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, android.content.pm.PackageManager.DONT_KILL_APP);
    }
    void exit(android.app.Activity a) {
        Intent h = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME); android.content.pm.ActivityInfo to = null; int best = -1000;
        for (android.content.pm.ResolveInfo r : getPackageManager().queryIntentActivities(h, 0))
            if (!r.activityInfo.packageName.equals(getPackageName()) && r.priority > best) { best = r.priority; to = r.activityInfo; }   // -1000 is Android's empty start-up page
        if (to == null) { android.widget.Toast.makeText(a, "This tablet has no other home screen", android.widget.Toast.LENGTH_LONG).show(); return; }
        if (prefs.contains("timeout") && Settings.System.canWrite(this)) Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, prefs.getInt("timeout", 60000));
        prefs.edit().putBoolean("washome", isHome()).remove("timeout").commit();
        homeEntry(false);
        a.startActivity(h.setClassName(to.packageName, to.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        a.finishAffinity();
    }

    /** From the clock to the six buttons, whatever was open before. */
    static Intent home(Context c) {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setClass(c, Deck.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    int theme() { return Math.max(0, prefs.getInt("theme", 0)) % Deck.THEMES; }

    // per theme: text, quieter text, accent, panel, control, text on accent, corner radius
    static final int[][] COLORS = {
        {0xFFF2F2F2, 0xFF8C8C8C, 0xFFF2F2F2, 0xFF121212, 0xFF2A2A2A, 0xFF000000, 16},
        {0xFF1B1D20, 0xFF55595E, 0xFF1B1D20, 0xFFF1F2F3, 0xFFD3D6D9, 0xFFFFFFFF, 20},
        {0xFFFFFFFF, 0xFFC9C9C9, 0xFFFFFFFF, 0xB0202020, 0x33FFFFFF, 0xFF202020, 34},
        {0xFFFF4A3D, 0xFFB03A30, 0xFFE8261C, 0xFF260304, 0xFF4D090A, 0xFF1C0203, 16},
        {0xFF3D3A2E, 0xFF857D68, 0xFF5D7A3C, 0xFFFFFEFB, 0xFFEFE8DA, 0xFFFFFFFF, 26},
        {0xFF161412, 0xFF5E574B, 0xFFD3281F, 0xFFF4EDDA, 0xFFDDD2B8, 0xFFF4EDDA, 0},
        {0xFF2B2B29, 0xFF74726B, 0xFFEE5A1C, 0xFFF8F7F3, 0xFFDEDCD4, 0xFFFFFFFF, 14},
        {0xFF0A0A0A, 0xFF3A3A3A, 0xFF0A0A0A, 0xFFFFFFFF, 0xFFE2E2E2, 0xFFFFFFFF, 0},
    };
    // the Exit button: colour, text on it
    static final int[][] POP = {
        {0xFFFF453A, 0xFFFFFFFF}, {0xFFD22F27, 0xFFFFFFFF}, {0xFFFF5A4F, 0xFFFFFFFF}, {0xFFFFB627, 0xFF1C0203},
        {0xFFDC7429, 0xFFFFFFFF}, {0xFFF0B51F, 0xFF161412}, {0xFFF2B705, 0xFF2B2B29}, {0xFFE11D1D, 0xFFFFFFFF},
    };
}
