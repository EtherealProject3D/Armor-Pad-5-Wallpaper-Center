# Build on Windows or Linux using the Android SDK and Java 17+.
param(
    [string]$PlatformJar = "$PSScriptRoot/android-35/android.jar",
    [string]$BuildTools = "$PSScriptRoot/sdk/android-15",
    [string]$R8Jar = "$PSScriptRoot/r8.jar",
    [string]$VersionTag,
    [string]$Keystore,
    [string]$KeyAlias = 'center'
)
$ErrorActionPreference = 'Stop'
function Confirm-ToolExit {
    if ($LASTEXITCODE -ne 0) { throw "Build step failed ($LASTEXITCODE)" }
}

$versionArgs = @()
$unsignedName = 'ArmorPad5Wallpaper-unsigned.apk'
if ($VersionTag) {
    # Numeric ordering makes rebuilds independent of the Actions run number.
    if ($VersionTag -cnotmatch '^v?(?<major>0|[1-9][0-9]{0,3})\.(?<minor>0|[1-9][0-9]{0,2})(?:\.(?<patch>0|[1-9][0-9]{0,2}))?(?<suffix>[-+][A-Za-z0-9._-]+)?\z') {
        throw 'Expected a release version such as v0.3 or v1.2.3'
    }
    $number = [long]$Matches.major * 1000000 + [long]$Matches.minor * 1000 + [long]$Matches.patch
    $code = $number * 2
    if ($Matches.suffix -like '-*') { $code-- }
    if ($code -le 2 -or $code -gt 2100000000) { throw 'Version is outside the supported Android version-code range' }
    $version = $VersionTag -creplace '^v',''
    $versionArgs = @('--replace-version','--version-name',$version,'--version-code',"$code")
    $unsignedName = "ArmorPad5Wallpaper-v$version-unsigned.apk"
}
$PlatformJar = (Resolve-Path -LiteralPath $PlatformJar).Path
$BuildTools = (Resolve-Path -LiteralPath $BuildTools).Path
$R8Jar = (Resolve-Path -LiteralPath $R8Jar).Path
$ext = if ($env:OS -eq 'Windows_NT') { '.exe' } else { '' }
if ($Keystore) { $Keystore = (Resolve-Path -LiteralPath $Keystore).Path }
$src = Join-Path $PSScriptRoot 'app'
$out = Join-Path $PSScriptRoot 'build'
$temp = Join-Path $out ([guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path "$temp/classes" -Force | Out-Null
Push-Location $temp
try {
    & "$BuildTools/aapt2$ext" compile --dir "$src/res" -o resources.zip
    Confirm-ToolExit
    & "$BuildTools/aapt2$ext" link --java . -o base.apk --manifest "$src/AndroidManifest.xml" -I $PlatformJar @versionArgs resources.zip
    Confirm-ToolExit
    javac --release 11 -encoding UTF-8 -classpath $PlatformJar -d classes "$src/Main.java" "$src/NativeCrop.java" "dev/pad/wallcenter/R.java"
    Confirm-ToolExit
    jar cf input.jar -C classes .
    Confirm-ToolExit
    java -cp $R8Jar com.android.tools.r8.D8 --min-api 35 --lib $PlatformJar --output . input.jar
    Confirm-ToolExit
    jar uf base.apk classes.dex
    Confirm-ToolExit
    & "$BuildTools/zipalign$ext" -f -p 4 base.apk "$out/$unsignedName"
    Confirm-ToolExit
    if ($VersionTag) {
        $badging = & "$BuildTools/aapt2$ext" dump badging "$out/$unsignedName"
        Confirm-ToolExit
        $package = $badging | Where-Object { $_ -like 'package: *' }
        if (!$package -or !$package.StartsWith("package: name='dev.pad.wallcenter' ") -or
                !$package.Contains("versionName='$version'") -or !$package.Contains("versionCode='$code'")) {
            throw 'Built APK has unexpected package or version metadata'
        }
        Write-Output $package
    }
    if ($Keystore) {
        $signer = "$BuildTools/lib/apksigner.jar"
        java -jar $signer sign --ks $Keystore --ks-key-alias $KeyAlias --v4-signing-enabled false --out "$out/ArmorPad5Wallpaper.apk" "$out/$unsignedName"
        Confirm-ToolExit
        java -jar $signer verify --verbose "$out/ArmorPad5Wallpaper.apk"
        Confirm-ToolExit
        Get-FileHash -Algorithm SHA256 -LiteralPath "$out/ArmorPad5Wallpaper.apk"
    } else {
        Write-Output "Unsigned build at $out/$unsignedName"
    }
} finally {
    Pop-Location
}
