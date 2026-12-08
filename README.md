# Link Shelf

**Save links on your phone, play them on your TV.** Link Shelf is a tiny Android TV app (about 1 MB) that keeps a
personal shelf of video and stream links on the TV and plays them straight away. No account, no cloud, no ads, no
tracking.

| On the TV | On your phone | Built-in player |
|---|---|---|
| ![TV list](docs/images/tv-list.png) | ![Phone page](docs/images/phone-page.png) | ![Player](docs/images/player.png) |

## What it does

- **Send to TV from your phone.** Open the address shown on the TV in your phone's browser, paste a link, tap
  *Send to TV*. It shows up on the TV instantly.
- **Drop a video, watch it on the TV.** Drag a video file from your computer onto the same page (or tap to pick
  one on a phone). The TV plays it while the browser sends it, so nothing is saved to the TV's storage.
- **Plays direct streams itself.** `.mp4`, `.mkv`, `.webm`, `.mov`, `.ts`, `.m3u8` (HLS), `.mp3`, `.m4a`, `.aac`,
  `.flac` and `.ogg` links open in a built-in ExoPlayer (Media3) player with remote-friendly controls.
- **Hands everything else to the right app.** YouTube links open in SmartTube or YouTube, web pages in a TV
  browser. Hold OK on any link to choose *built-in player*, *another app* or *delete*.
- **Private by design.** Links are stored in one JSON file inside the app on the TV. The phone page runs only
  while the app is open on screen and is reachable only from your home network.
- **Light.** Plain Java, no libraries except Media3. Fine on a 1 GB TV.

## Install

Download `LinkShelf-vX.Y.Z.apk` from the [Releases](../../releases) page, then get it onto the TV with any one
of these:

| Option | How |
|---|---|
| **USB drive** | Copy the APK to a USB stick, plug it into the TV, open it with a file manager app on the TV (for example *X-plore* or *File Commander*) and choose Install. |
| **Send Files to TV** | Install the free *Send Files to TV* app on the TV and on your phone or computer, send the APK over Wi-Fi, then open it on the TV to install. |
| **Downloader app** | Install *Downloader* on the TV, enter the APK's release URL, and install when the download finishes. |
| **Cloud drive** | Put the APK in Google Drive or similar, open it on the TV with a file manager or browser that can reach it, and install. |
| **ADB** | `adb connect <tv ip>:5555` then `adb install LinkShelf-vX.Y.Z.apk` from a computer on the same Wi-Fi. |

For every option except ADB, the TV will ask to allow "install unknown apps" for the app you opened the APK
with: allow it once. Then open **Link Shelf** from the apps row.

Requires Android 5.0 (API 21) or newer. Works on Android TV and Google TV; it needs no touchscreen.

## Use it

Short version: open the app on the TV, open the address it shows on your phone, paste a link, press OK on it on
the TV. The full walkthrough, with tips and fixes, is in the **[tutorial](docs/TUTORIAL.md)**.

## Build from source

You need JDK 17 and the Android SDK (platform 34, build-tools 34.0.0).

```bash
./gradlew assembleRelease
# app/build/outputs/apk/release/app-release.apk
```

## Releases

Pushing a tag such as `v1.0.0` builds the APK in GitHub Actions and publishes it as a release asset. Setup,
including a stable signing key, is in [docs/RELEASING.md](docs/RELEASING.md).

## Limits

- The phone page has no password. Anyone on your Wi-Fi can open it while the app is on screen.
- 4K and other very heavy videos can fail on TVs with weak decoders; the player then tries a software decoder
  and may stutter. See the [tutorial's troubleshooting](docs/TUTORIAL.md#troubleshooting).
- A dropped video plays only while the page stays open and the sending device stays awake.
- Only direct media links play inside the app. Sites that need a login or hide the file behind a web page do not.

## License

[MIT](LICENSE)
