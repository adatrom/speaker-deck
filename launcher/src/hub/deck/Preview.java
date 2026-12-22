package hub.deck;

import android.app.Activity;
import android.content.*;
import android.os.*;
import android.view.WindowManager;

/** The clock, opened by hand from the home page or the settings page. Stays until touched while the charger is in. */
public class Preview extends Activity {
    final BroadcastReceiver power = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) {
        if (i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    } };
    IdleView view;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        view = new IdleView(this, getWindow(), new Runnable() { public void run() { leave(); } });
        setContentView(view);
    }
    @Override protected void onStart() { super.onStart(); registerReceiver(power, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); }
    @Override protected void onStop() { super.onStop(); unregisterReceiver(power); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) App.fullScreen(view); }
    @Override public void onBackPressed() { leave(); }
    void leave() { startActivity(App.home(this)); overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out); finish(); }
}
