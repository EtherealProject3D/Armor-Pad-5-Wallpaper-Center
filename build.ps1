# Build the Android 15 APK using a local Android SDK and Java 17+.
param(
    [string]$PlatformJar = "$PSScriptRoot/android-35/android.jar",
    [string]$BuildTools = "$PSScriptRoot/sdk/android-15",
    [string]$R8Jar = "$PSScriptRoot/r8.jar",
    [string]$Keystore,
    [string]$KeyAlias = 'center'
)
$ErrorActionPreference = 'Stop'
function Confirm-ToolExit {
    if ($LASTEXITCODE -ne 0) { throw "Build step failed ($LASTEXITCODE)" }
}

$PlatformJar = (Resolve-Path -LiteralPath $PlatformJar).Path
$BuildTools = (Resolve-Path -LiteralPath $BuildTools).Path
$R8Jar = (Resolve-Path -LiteralPath $R8Jar).Path
if ($Keystore) { $Keystore = (Resolve-Path -LiteralPath $Keystore).Path }
$src = Join-Path $PSScriptRoot 'app'
$out = Join-Path $PSScriptRoot 'build'
$temp = Join-Path $out ([guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path "$temp/classes" -Force | Out-Null
Push-Location $temp
try {
    & "$BuildTools/aapt2.exe" compile --dir "$src/res" -o resources.zip
    Confirm-ToolExit
    & "$BuildTools/aapt2.exe" link --java . -o base.apk --manifest "$src/AndroidManifest.xml" -I $PlatformJar resources.zip
    Confirm-ToolExit
    javac --release 11 -encoding UTF-8 -classpath $PlatformJar -d classes "$src/Main.java" "$src/NativeCrop.java" "dev/pad/wallcenter/R.java"
    Confirm-ToolExit
    jar cf input.jar -C classes .
    Confirm-ToolExit
    java -cp $R8Jar com.android.tools.r8.D8 --min-api 35 --lib $PlatformJar --output . input.jar
    Confirm-ToolExit
    jar uf base.apk classes.dex
    Confirm-ToolExit
    & "$BuildTools/zipalign.exe" -f -p 4 base.apk "$out/ArmorPad5Wallpaper-unsigned.apk"
    Confirm-ToolExit
    if ($Keystore) {
        $signer = "$BuildTools/lib/apksigner.jar"
        java -jar $signer sign --ks $Keystore --ks-key-alias $KeyAlias --v4-signing-enabled false --out "$out/ArmorPad5Wallpaper.apk" "$out/ArmorPad5Wallpaper-unsigned.apk"
        Confirm-ToolExit
        java -jar $signer verify --verbose "$out/ArmorPad5Wallpaper.apk"
        Confirm-ToolExit
        Get-FileHash -Algorithm SHA256 -LiteralPath "$out/ArmorPad5Wallpaper.apk"
    } else {
        Write-Output "Unsigned build at $out/ArmorPad5Wallpaper-unsigned.apk"
    }
} finally {
    Pop-Location
}
