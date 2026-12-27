<p align="center">
  <img src="docs/icon.png" width="96" alt="Blue Armor Pad 5 Wallpaper icon with white mountains and a yellow sun">
</p>

<h1 align="center">Armor Pad 5 Wallpaper</h1>

<p align="center">
  Keep the same point of your wallpaper centered when you rotate your Ulefone Armor Pad 5 Pro.
</p>

<p align="center">
  <strong><a href="https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/releases/latest/download/ArmorPad5Wallpaper.apk">Download the latest APK</a></strong>
  &nbsp; · &nbsp; <a href="https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/releases/latest">Release notes</a>
</p>

**Check your firmware before installing.** This community-built app supports the **Ulefone Armor Pad 5 Pro** running **Android 15** with build **`GQ8000BF3_NEEA_V13`**. Check *Settings → About tablet* for the build number. Use the tablet’s owner profile and its standard 1200 × 1920 display resolution.

<p align="center">
  <a href="docs/portrait.png"><img src="docs/portrait.png" width="27%" alt="Portrait layout with the two crop previews above the screen selection controls"></a>
  &nbsp;
  <a href="docs/landscape.png"><img src="docs/landscape.png" width="69%" alt="Landscape layout with the two crop previews beside the screen selection controls"></a>
</p>

## What’s new in v0.2

**Wallpaper Center** is now **Armor Pad 5 Wallpaper**. The new blue icon and dark interface accompany a layout that moves the controls beside the previews in landscape. You can try the included [mountain scene](app/res/drawable-nodpi/ridgeline.png) or choose your own image. The confirmation dialog tells you which image and screens you’re about to change.

## Install or update

1. On your tablet, [download the latest APK](https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/releases/latest/download/ArmorPad5Wallpaper.apk) and open `ArmorPad5Wallpaper.apk` when the download finishes.
2. Tap **Install** or **Update**. If Android prompts you to allow installation from your browser or file manager, you can turn that permission off again afterward.
3. Open **Armor Pad 5 Wallpaper**. If you installed [v0.1](https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/tree/v0.1) from this repository, v0.2 updates it in place. Both versions use the same package and signing key. [View the v0.2 APK checksum](https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/blob/v0.2/downloads/SHA256SUMS.txt).

## Set a wallpaper

1. Tap **Choose image** or keep the included mountain scene. A 1920 × 1920 PNG works best. The app takes a square from the center of wider or taller images first.
2. Check the **Portrait** and **Landscape** previews. For the best result, keep the subject near the middle of the image.
3. Choose **Home screen**, **Lock screen**, or **Both screens**. Keep a copy of your previous image if you want to restore it later.
4. Tap **Apply wallpaper**, review the confirmation, and tap **Apply**. Return to the home screen and rotate the tablet.

Android keeps the static wallpaper after you close the app. Use Armor Pad 5 Wallpaper for each new picture because another wallpaper picker may replace the saved crops. The app leaves your display density and system-wide wallpaper defaults alone.

## How it works

On the test tablet, the default crop shifted the wallpaper 180 pixels left in portrait. The app gives Android a centered rectangle for each orientation and checks that Android predicts the same crops shown in the previews. This uses a firmware-specific Android interface, so the app checks the model, build, Android version, and profile before enabling changes.

The app requests only `android.permission.SET_WALLPAPER`. Android’s document picker provides access to the image you choose. The app processes it locally and needs no internet permission, background service, live wallpaper, root, or ADB.

## Testing and development

We verified the v0.2 in-place update and both layouts on an Armor Pad 5 Pro. The screenshots above came from that tablet. The unchanged crop code was tested in v0.1 using a 1920 × 1920 PNG on **Both screens**. The wallpaper stayed centered in portrait and landscape after the app stopped. Separate home and lock changes, non-square images, and persistence across a reboot still need device testing.

GitHub Actions produces an unsigned APK for maintainers. For installation, use the signed APK linked at the top of this page. See [Building the app](BUILDING.md) for local build steps and crop coordinates, or [Release downloads](BUILDING.md#release-downloads) for the signing and publishing process.

When [reporting a problem](https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/issues), include your build number, launcher, image dimensions, and screen selection. Please omit device serial numbers and private images.
