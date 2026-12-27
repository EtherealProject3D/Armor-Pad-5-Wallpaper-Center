# Building Armor Pad 5 Wallpaper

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

This produces `build/ArmorPad5Wallpaper-unsigned.apk` using the manifest defaults. To match a release build, add the release version, for example `./build.ps1 @tools -VersionTag v0.3`. This produces `build/ArmorPad5Wallpaper-v0.3-unsigned.apk`. Android requires a signature before installation.

## Sign your own build

Use an existing private keystore or create one in a location outside the checkout. In the example below, replace the path with a directory you control. Run the key generation command only once.

```powershell
$key = "D:/private/center.p12"
keytool -genkeypair -storetype PKCS12 -keystore $key -alias center -keyalg RSA -keysize 3072 -validity 9000 -dname "CN=Wallpaper Center Local Build"
./build.ps1 @tools -Keystore $key -KeyAlias center
```

Enter passwords at the prompts. Keep the key and its password private. The signed build appears in `build/ArmorPad5Wallpaper.apk`. Android requires the same signing key for in-place updates. A locally generated key cannot update the distributed APK.

## Release downloads

[Build unsigned APK](https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/actions/workflows/build-unsigned.yml) builds the tagged source when a release is published or a `v*` tag is pushed. It has read-only repository access and no signing credentials. The signing key and its password stay on the maintainer's computer.

**Keep the public download working.** Only mark a release as latest after attaching the locally signed file named `ArmorPad5Wallpaper.apk`. Publishing a stable release without that file can break the README button until you add it.

### Build before publishing

1. Push the intended version tag, or choose **Run workflow** under **Build unsigned APK**. For a manual run, select the source branch and enter the intended version, for example `v0.3`. Tag the same commit when you release.
2. Open the completed run. Check the source commit, download the unsigned APK from the summary, and compare its SHA-256 with the summary. The artifact is retained for up to 30 days.
3. Sign locally with the original release keystore. The following PowerShell example uses Android SDK Build Tools 35.0.0. Substitute the correct paths and version. Enter the password at the prompt.

```powershell
$signer = "$env:ANDROID_HOME/build-tools/35.0.0/apksigner.bat"
Get-FileHash .\ArmorPad5Wallpaper-v0.3-unsigned.apk -Algorithm SHA256
& $signer sign --ks "D:/private/center.p12" --ks-key-alias center --v4-signing-enabled false --out ArmorPad5Wallpaper.apk ArmorPad5Wallpaper-v0.3-unsigned.apk
& $signer verify --verbose --print-certs ArmorPad5Wallpaper.apk
```

4. Confirm the signer certificate SHA-256 is `ab8abc1b3dc855c8591735f57a845467575e2cd86bc9ab479f8c530be47ab2fd`. Attach `ArmorPad5Wallpaper.apk` to the draft and publish. Never upload the keystore, password, or unsigned artifact as a release asset.

### Build after creating a release

To start the build from GitHub's release form, publish as a **prerelease**. Download and sign the resulting Actions artifact as above, add the signed file, and promote the release to stable. This keeps the previous signed version available while the new build is being prepared.

[Attach signed APK](https://github.com/EtherealProject3D/Armor-Pad-5-Wallpaper-Center/actions/workflows/release-apk.yml) verifies the package, version, certificate and attachment on publication or promotion. If only a signed versioned APK is supplied, it adds a copy under the stable name. It waits for local signing if no signed build is available. Run it manually with the release tag after adding an APK to an existing release. It never overwrites a conflicting attachment.

### Version rules

Use increasing tags such as `v0.3`, `v0.3.1`, and `v1.0`. The app displays the version without the leading `v`. The Android version code is twice `major × 1000000 + minor × 1000 + patch`, with a missing patch treated as zero. A hyphenated prerelease uses one less than the corresponding stable code. Use a new numeric version for each distinct update. For instance, `v0.3` and `v0.3.0` produce the same code. For a prerelease that will be promoted without rebuilding, use the final tag and GitHub's prerelease checkbox.

## How the app centers the image

[Main.java](app/Main.java) takes the centered square and prepares a 1920 × 1920 canvas. Compatible 1920 × 1920 PNGs up to 16 MiB are passed through unchanged. Other still images are decoded and rendered as PNGs.

[NativeCrop.java](app/NativeCrop.java) uses the Android 15 wallpaper service under the app's own identity. It previews and submits the following source rectangles. Right and bottom boundaries are exclusive.

| Orientation | Left | Top | Right | Bottom |
| --- | ---: | ---: | ---: | ---: |
| Portrait | 360 | 0 | 1560 | 1920 |
| Landscape | 0 | 360 | 1920 | 1560 |

The internal Binder transaction numbers and parcel layout were checked against this specific firmware. Before supporting other builds, verify the service interface, orientation constants and crop predictions on the target firmware. Test with a backed-up image and verify both orientations after closing the app.
