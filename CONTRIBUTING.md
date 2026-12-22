# Working on Speaker Deck

Thank you for wanting to help! Fork the project, change what you like and open a pull request. Small changes are welcome too.

## How it is put together

It is a small Android launcher in plain Java, with no libraries and no Gradle.

| Where | What |
|---|---|
| `launcher/src/hub/deck/Deck.java` | Home page: 6 buttons, volume, theme and clock buttons. The `LAYOUT` table holds the positions for each theme |
| `launcher/src/hub/deck/IdleView.java` | The clock with song and cover |
| `launcher/src/hub/deck/Sleep.java`, `Preview.java` | The clock as the tablet's screen saver, and opened by hand |
| `launcher/src/hub/deck/Prefs.java` | Settings page and welcome page |
| `launcher/src/hub/deck/App.java` | Shared state, Spotify messages, cover, night dimming, colors |
| `launcher/test/Check.java` | A small check of night hours and brightness, run by every build |
| `themes/themes.html`, `manga.js` | The home page design of all themes |
| `themes/idle.html` | The clock design of all themes |

The themes are web pages. Two scripts turn them into the pictures in `launcher/res/drawable-nodpi`, so the tablet only has to copy pictures. That keeps it fast on old hardware.

## Build it (Windows)

You need JDK 17 and the Android SDK with **platform 28** and **build-tools 34**. Set `JAVA_HOME` and `ANDROID_HOME`, then run:

```powershell
powershell -ExecutionPolicy Bypass -File launcher\build.ps1
```

This makes `launcher\SpeakerDeck.apk`. The first build creates your own signing key, `launcher\deck.keystore`. Never publish that file. Android treats your build as a different app than the released one, so uninstall the released one before you install yours.

Install it with:

```powershell
adb install -r launcher\SpeakerDeck.apk
```

## Change a theme

Open `themes/themes.html?t=1` in a browser (`t` is 1 to 8), or `themes/idle.html?t=1` for the clock. When you like it, make the pictures again and build. This uses Microsoft Edge:

```powershell
powershell -ExecutionPolicy Bypass -File launcher\render-art.ps1
powershell -ExecutionPolicy Bypass -File launcher\render-idle.ps1
```

Keep the theme button in the same spot in every theme, so people can find it without looking.

## Good to know

- Everything is drawn on a 1024 × 600 page and scaled to the screen.
- Song info comes from Spotify's "Device broadcast status" messages. Many old tablets block the usual ways.
- The clock over other apps is an Android screen saver. If it is not set up, the home page starts the clock itself.
- Night dimming works on the launcher and the clock, not inside Spotify.
