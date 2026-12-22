![Speaker Deck: turn an old Android tablet into a Spotify speaker hub](docs/images/hero.png)

# Speaker Deck

**Got an old tablet in a drawer? Turn it into a Spotify speaker hub.**

Plug it into your speakers, leave it on, and play music to it from your phone. The screen shows 6 big buttons, and a big clock with your song and album cover when nobody touches it.

It is made for old and slow tablets. I use it on a Lenovo Tab M7 from 2019 with only 1 GB of memory. The whole app is about 2 MB, with no ads and no account of its own.

### [⬇ Download Speaker Deck](https://github.com/adatrom/speaker-deck/releases/latest/download/SpeakerDeck.apk)

## How to set it up

1. **Download** it. Open this page on the tablet and tap the download link above.
2. **Install** it. Tap the downloaded file. If the tablet asks, allow installing from this source.
3. **Open Speaker Deck** and tap the buttons on the welcome page. Each one opens the right tablet page for you, and you can skip any of them.
4. **Open Spotify** on the tablet and log in.

That's it. On your phone, play a song in Spotify, tap the devices icon and pick the tablet.

![The welcome page with four steps](docs/images/setup.png)

> **To see the song and cover on the clock:** open Spotify's settings on the tablet and turn on **Device broadcast status**.

## What you get

- **6 big buttons:** Spotify, Settings, Screen Off, Previous, Play/Pause and Next, plus a volume slider.
- **A big clock** with the song, artist and cover. It appears by itself, or when you tap the clock button.
- **8 themes.** The theme button is always in the top right corner.
- **A brightness slider**, and night dimming so it doesn't light up the room. You choose the hours.
- **An Exit button** in Settings that takes you back to the normal tablet.

![The 8 themes](docs/images/themes.png)

Every theme has its own clock:

![The 8 clocks](docs/images/clocks.png)

<sub>The song and cover in these pictures are made up.</sub>

## Will it work on my tablet?

It installs on **Android 6 and newer**. So far it has only been tested on one tablet, a Lenovo Tab M7 (TB-7305X) with Android 9. If you try it on another one, please [tell us how it went](https://github.com/adatrom/speaker-deck/issues), even if it just worked.

You also need the Spotify app, and Spotify decides which Android versions it still supports.

## Questions

**The clock doesn't appear by itself.** It only does that while the tablet is charging. You can change the waiting time in Settings.

**How do I get my old home screen back?** Open Settings in Speaker Deck and tap **Exit**. To come back, open Speaker Deck from your apps.

**How do I remove it?** If you turned on the Screen Off button, first turn off Speaker Deck under "Device admin apps" in the tablet's security settings. Then uninstall it like any other app.

**What does it do online?** Only one thing: it asks Spotify for the cover of the song that is playing.

## Take it and make it better

This project is open to everyone. Copy it, change it, improve it, or build something new from it. You don't have to ask.

Some ideas:

- Test it on other tablets and older Android versions
- Upright (portrait) mode and other screen shapes
- New themes
- Other music apps
- Other languages

Know how to code? Start with [CONTRIBUTING.md](CONTRIBUTING.md). Don't code? Ideas and bug reports in [Issues](https://github.com/adatrom/speaker-deck/issues) help just as much.

## How it was made

I had the idea, the old tablet and the opinions. [Claude](https://claude.com/claude-code) wrote the code and drew the themes while we talked it through.

The idea was inspired by [PhoneBox](https://github.com/ersinkoc/phonebox), which turns an old Android phone into a desk panel. I use it on my other Android. The manga theme is there because I'm a fan of Tatsuki Fujimoto.

## License

The code is free to use under the [MIT License](LICENSE). Two things are not covered by it: the Spotify name and logo belong to Spotify, and the manga theme is fan art inspired by *Chainsaw Man*, whose characters belong to their owners.

Speaker Deck is a hobby project. It is not made or approved by Spotify.
