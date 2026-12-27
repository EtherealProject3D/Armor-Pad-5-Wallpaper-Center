# Building Wallpaper Center 0.1

The application has no third-party runtime dependencies. It uses Java and Android SDK tools directly. The Windows build script expects PowerShell and a JDK with `java`, `javac`, `jar` and `keytool` on PATH. The tested JDK was 25 and the Java source target is 11.

## Build

Install Android SDK Platform 35 and Windows Build Tools 35.0.0. Download [R8 8.7.18 from Google's Maven repository](https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.7.18/r8-8.7.18.jar) as `r8.jar` in this directory.

In PowerShell, from the project root, set `$sdk` to your Android SDK directory if `ANDROID_HOME` is unset.

```powershell
$sdk = $env:ANDROID_HOME
$tools = @{
    PlatformJar = "$sdk/platforms/android-35/android.jar"
    BuildTools = "$sdk/build-tools/35.0.0"
    R8Jar = "./r8.jar"
}
./build.ps1 @tools
```

This produces `build/WallpaperCenter-unsigned.apk`. Android requires a signature before installation. The packaged APK in `downloads/` is already signed.

## Sign your own build

Use an existing private keystore or create one in a location outside the checkout. In the example below, replace the path with a directory you control. Run the key generation command only once.

```powershell
$key = "D:/private/center.p12"
keytool -genkeypair -storetype PKCS12 -keystore $key -alias center -keyalg RSA -keysize 3072 -validity 9000 -dname "CN=Wallpaper Center Local Build"
./build.ps1 @tools -Keystore $key -KeyAlias center
```

Enter passwords at the prompts. Keep the key and its password private. The signed build appears in `build/WallpaperCenter.apk`. Android requires the same signing key for in-place updates. A locally generated key cannot update the distributed APK.

## How the app centers the image

[Main.java](app/Main.java) takes the centered square and prepares a 1920 × 1920 canvas. Compatible 1920 × 1920 PNGs up to 16 MiB are passed through unchanged. Other still images are decoded and rendered as PNGs.

[NativeCrop.java](app/NativeCrop.java) uses the Android 15 wallpaper service under the app's own identity. It previews and submits the following source rectangles. Right and bottom boundaries are exclusive.

| Orientation | Left | Top | Right | Bottom |
| --- | ---: | ---: | ---: | ---: |
| Portrait | 360 | 0 | 1560 | 1920 |
| Landscape | 0 | 360 | 1920 | 1560 |

The internal Binder transaction numbers and parcel layout were checked against this specific firmware. Before supporting other builds, verify the service interface, orientation constants and crop predictions on the target firmware. Test with a backed-up image and verify both orientations after closing the app.
