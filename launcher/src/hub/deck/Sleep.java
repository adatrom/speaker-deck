package hub.deck;

import android.service.dreams.DreamService;

/** Android starts this when nobody has touched the tablet for the chosen time. The theme button works on it; any other touch opens the six buttons (after Exit: what was there before). */
public class Sleep extends DreamService {
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (App.me.idle() == 0) { finish(); return; }   // clock switched off: let the screen go dark
        setInteractive(true); setFullscreen(true);
        App.dim(getWindow(), true);
        setContentView(new IdleView(this, getWindow(), new Runnable() { public void run() { if (!App.me.out()) startActivity(App.home(Sleep.this)); wakeUp(); } }));
    }
}
