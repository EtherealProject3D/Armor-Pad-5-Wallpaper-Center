# Wallpaper Center for Ulefone Armor Pad 5 Pro

If your wallpaper looks centered in landscape but shifts left in portrait, Wallpaper Center lets you set a single static image with a separate centered crop for each orientation. Android keeps the wallpaper after you close the app. You don't need root, ADB, a computer, or a live wallpaper service.

**Check compatibility first.** Version 0.1 only runs on the **Armor Pad 5 Pro** with **Android 15**, build **`GQ8000BF3_NEEA_V13`**, in the tablet's owner profile. Check your build number under *Settings → About tablet*. The app expects a 1200 × 1920 display.

**[Download WallpaperCenter.apk · v0.1 · 21 KB](https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/raw/refs/tags/v0.1/downloads/WallpaperCenter.apk)**

## Install and set a wallpaper

1. Open the APK download on the tablet. If Android asks, allow this browser or file manager to install the APK. You can turn that permission off again after installation.
2. Open **Wallpaper Center** and tap **Choose image**. A square 1920 × 1920 PNG works best.
3. Check both previews. The app takes a square from the middle of the picture, so a wide or tall photo can lose content near the edges.
4. Choose **Home**, **Lock**, or **Both**, then tap **Apply wallpaper** and confirm. **Both** replaces the wallpaper on both screens. Keep a copy of your previous picture if you want to change back.
5. Return to the home screen and rotate the tablet. You can close the app.

Use Wallpaper Center again for each new image. Another wallpaper picker may overwrite the saved crops. This app leaves the system's default cropping rules and display density unchanged.

## What was tested

On one Armor Pad 5 Pro at 260 DPI, the standard crop shifted the image center 180 pixels left in portrait. After applying a 1920 × 1920 PNG to **Both** and stopping the app, the same point in the image appeared at the center of each screen.

| Orientation | Screen size | Image center on screen after applying |
| --- | --- | --- |
| Portrait | 1200 × 1920 | (600, 960) |
| Landscape | 1920 × 1200 | (960, 600) |

Home-only and lock-only changes, non-square images, and persistence across a reboot have not been tested on hardware.

## Permissions and privacy

The app requests only `android.permission.SET_WALLPAPER`. It reads the selected file through Android's document picker and processes it locally. It has no internet permission, analytics, ads, or background service.

The APK is signed. Its SHA-256 checksum is [available here](downloads/SHA256SUMS.txt).

## Why the firmware matters

This version uses Android 15's internal wallpaper interface to specify two crops. The interface can change with firmware updates. The app checks the device, build and profile, then asks Android to predict the crops before writing. It stops if the prediction differs from the previews.

See the [source and build instructions](BUILDING.md). To report a problem, include your build number, Android version, launcher, image dimensions, and which screen you chose. Leave out serial numbers and private images.
