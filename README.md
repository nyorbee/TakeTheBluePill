# TakeTheBluePill

A **Dynamic Island for Android, in the style of DOS**. When something is playing (a podcast in AntennaPod, music, an audiobook), a small island appears around the front camera with the cover art, an equalizer and the time left. Tap it to expand: title, a progress bar made of blocks, elapsed and remaining time, and big previous / rewind / play / forward / next keys. When nothing is playing, the island disappears.

Everything is drawn with the original IBM VGA 8x16 font, pixel-sharp, in Norton Commander colours, or one of 18 themes from real DOS-era programs.

Prefer a clean, modern look? Try its sister app **[TakeTheRedPill](https://github.com/nyorbee/TakeTheRedPill)** – same features, different style.

<p align="center">
  <img src="screenshots/collapsed.png" width="600" alt="Collapsed island"><br>
  <img src="screenshots/expanded.png" width="600" alt="Expanded island">
</p>

<p align="center">
  <img src="screenshots/setup.png" width="200" alt="First run setup">
  <img src="screenshots/settings.png" width="200" alt="Settings">
  <img src="screenshots/gestures.png" width="200" alt="Gestures">
  <img src="screenshots/profile.png" width="200" alt="Per-app profile">
</p>

## Why this exists

Apps like DynamicSpot do this well, but they're closed source, with ads and paid extras. This one is small and open source, has no ads and no internet permission, does only media, and looks like it came out of 1992.

## Features

- **Collapsed island** around the camera: cover art, an animated equalizer and (optionally) the remaining time. With the time on, the cover and equalizer sit on the left and the time on the right of the camera, kept tight. On phones with the camera in a corner, everything moves to the side with room.
- **Expanded island**: title (scrolls when too long), artist / podcast, block progress bar `███░░░`, elapsed and remaining time, big DOS-style keys. Choose all five `|◄ «10 ▐▐ 30» ►|`, only seeking `«10 ▐▐ 30»` or only previous / next `|◄ ▐▐ ►|`.
- **Remaining time respects playback speed**: at 1.5x, 30 minutes left shows as `-20:00`, with a `1.5x` badge.
- **7 equalizers**: bars, LED segments, Cubic Player (green/yellow/red), mirrored wave, falling peaks, oscilloscope, DOS shade characters `░▒▓█`. Or none.
- **18 themes from real DOS-era software**: Norton Commander, Turbo Pascal 7, MS-DOS Edit / QBasic, Award BIOS, AMI BIOS, Turbo Vision (dialog, error, help), DOS prompt, green and amber monochrome monitors, Windows 9x blue screen, the MS-DOS Shell colour schemes Hot Pink, Emerald City and Turquoise (from DOSSHELL.INI), Windows 3.1, and the two 4-colour CGA game palettes.
- **Theme matched to the cover art**: the main colour of the cover picks the theme (red → Turbo Vision error, orange / yellow / brown → amber monitor, green → green monitor, blue → Win 9x, pink → Hot Pink, white → Windows 3.1, and so on), and a second colour picks between similar ones (blue with red → Award BIOS, blue with yellow → Turbo Pascal, white with green → Emerald City...). Or use any colour from a colour wheel / hex, or the colour taken from the cover.
- **Configurable gestures** on the collapsed and the expanded island: tap, double tap, hold, swipe left, swipe right. Each one can rewind, fast forward, skip, play / pause, open the player, hide, expand or collapse the island.
- **Optional seeking** with the progress bar (off by default, so you don't skip by accident).
- **Hiding rules**: the expanded island collapses after N seconds, the collapsed one can hide after N seconds and comes back on a new track or on pause / resume, hiding after pause can be set from 1 to 60 seconds or never, a gesture can hide it on demand (optionally only while paused), and the island always hides when the player ends playback. It also hides in landscape (optional) and on the lock screen.
- **Size and position** sliders, a "Fit to camera" button that reads the camera cut-out, a gap-around-camera slider, and a **demo mode** that shows the real island while you change settings.
- **Per-app filter**: the island shows only the players you pick (AntennaPod is picked on first start). New apps are added from a searchable list.
- **Per-app profiles**: give any player its own colours, equalizer, keys, gestures and hiding rules, e.g. a music player that skips tracks on swipe while your podcast app rewinds. A profile keeps only what you change; everything else follows the main settings.
- **Settings backup**: export all settings, including profiles, to a JSON file and import them on another phone.
- **Vibration** on keys and gestures (optional).
- **First run setup** that walks you through every permission, with extra steps for Xiaomi / Redmi / Poco (HyperOS) and Samsung, and a link to [dontkillmyapp.com](https://dontkillmyapp.com) for other brands. Each step shows whether it's done, plus overall progress.
- **Polish and English**: Polish on phones set to Polish, English everywhere else.
- **No internet permission**. Nothing ever leaves the phone.

<p align="center">
  <img src="screenshots/themes.png" width="700" alt="18 DOS-era themes">
</p>

<p align="center">
  <img src="screenshots/equalizers.gif" width="420" alt="Equalizers">
</p>

## Permissions

| Permission | Why |
|---|---|
| Notification access | The only way for an app to see what's playing (title, cover, position) and to control the player. Notification content is not read. |
| Accessibility (optional, recommended) | Lets the island sit **above** the status bar, around the camera. Without it, the island hangs just below the status bar. The service does not read the screen and you're asked for consent first. |
| Display over other apps | Needed if accessibility is off. Also helps opening the player with a hold. |
| Unrestricted battery | So Android doesn't kill the app in the background. |

On Android 13 and newer, apps installed outside the Play Store can't get notification access or accessibility until you allow it: **App info → ⋮ → Allow restricted settings**. The setup screen tells you when and has a button for it.

## Download

Get the latest `.apk` from [Releases](../../releases) and install it (allow installing from unknown sources when Android asks).

## Requirements

- Android 10 or newer
- A player that shows a media notification with controls (AntennaPod, Spotify, YouTube Music, Pocket Casts, most others)
- Tested on a Poco X8 Pro Max with HyperOS. Other phones should work. If something looks off, open an issue with your phone model.

## Building from source

Plain Java, no external libraries. The island is drawn on a `Canvas`, and the settings are a WebView page (`app/src/main/assets/index.html`).

1. Open the folder in **Android Studio** and wait for the Gradle sync.
2. **Build → Generate Signed App Bundle or APK → APK**, create a keystore (keep it outside the repo), choose `release`.
3. Output: `app/release/app-release.apk`.

## Credits

Font: **Px437 IBM VGA 8x16** from [The Ultimate Oldschool PC Font Pack](https://int10h.org/oldschool-pc-fonts/) by VileR, licensed [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) (`app/src/main/assets/vga-LICENSE.txt`).

## Privacy

No data is collected or shared, and the app has no internet permission. See [PRIVACY.md](PRIVACY.md).

## License

MIT (the font keeps its own CC BY-SA 4.0 license)

## Author

Made by [IT Guy](https://itguy.com.pl)
