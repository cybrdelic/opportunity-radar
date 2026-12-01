# Hand-builds the Opportunity Radar APK with Android SDK command-line tools.
# No Gradle, no Android Studio. Produces build\opportunity-radar.apk (signed, debug key).
$ErrorActionPreference = "Stop"

$app   = $PSScriptRoot
$root  = "C:\android-build"
$sdk   = "$root\sdk"
$jdk   = (Get-ChildItem "$root\jdk\*\bin\javac.exe" | Select-Object -First 1).Directory.Parent.FullName
$bt    = "$sdk\build-tools\35.0.0"
$plat  = "$sdk\platforms\android-35\android.jar"
$env:JAVA_HOME = $jdk

$aapt2     = "$bt\aapt2.exe"
$d8        = "$bt\d8.bat"
$zipalign  = "$bt\zipalign.exe"
$apksigner = "$bt\apksigner.bat"
$keytool   = "$jdk\bin\keytool.exe"
$javac     = "$jdk\bin\javac.exe"

$build = "$app\build"
function Assert-LastExit($step) {
    if ($LASTEXITCODE -ne 0) {
        throw "$step failed with exit code $LASTEXITCODE"
    }
}
Remove-Item $build -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$build\compiled","$build\gen","$build\classes","$build\dex" | Out-Null

Write-Host "1/7 compile resources"
& $aapt2 compile --dir "$app\res" -o "$build\compiled\res.zip"
Assert-LastExit "aapt2 compile"

Write-Host "2/7 link resources + manifest (generates R.java)"
& $aapt2 link -o "$build\base.apk" `
    -I $plat `
    --manifest "$app\AndroidManifest.xml" `
    -R "$build\compiled\res.zip" `
    -A "$app\assets" `
    --java "$build\gen" `
    --auto-add-overlay `
    --min-sdk-version 29 --target-sdk-version 35
Assert-LastExit "aapt2 link"

Write-Host "3/7 javac"
$srcs = Get-ChildItem "$app\src","$build\gen" -Recurse -Filter *.java | ForEach-Object FullName
& $javac -source 17 -target 17 -cp $plat -d "$build\classes" $srcs
Assert-LastExit "javac"

Write-Host "4/7 dex (d8)"
# Jar the classes first so the d8 invocation stays a single short arg (avoids
# the Windows command-line length limit once the class count grows).
$jar = "$jdk\bin\jar.exe"
& $jar cf "$build\classes.jar" -C "$build\classes" .
Assert-LastExit "jar"
& $d8 --min-api 29 --lib $plat --output "$build\dex" "$build\classes.jar"
Assert-LastExit "d8"

Write-Host "5/7 add classes.dex into apk"
Copy-Item "$build\base.apk" "$build\unsigned.apk" -Force
Push-Location "$build\dex"
& "$bt\aapt.exe" add "$build\unsigned.apk" classes.dex
Assert-LastExit "aapt add classes.dex"
Pop-Location

Write-Host "6/7 zipalign"
& $zipalign -f -p 4 "$build\unsigned.apk" "$build\aligned.apk"
Assert-LastExit "zipalign"

Write-Host "7/7 sign (debug keystore)"
$ks = "$root\debug.keystore"
if (-not (Test-Path $ks)) {
    & $keytool -genkeypair -keystore $ks -alias androiddebugkey `
        -storepass android -keypass android -keyalg RSA -keysize 2048 `
        -validity 10000 -dname "CN=cybrdelic, O=cybrdelic, C=US" | Out-Null
    Assert-LastExit "keytool"
}
& $apksigner sign --ks $ks --ks-pass pass:android --key-pass pass:android `
    --out "$build\opportunity-radar.apk" "$build\aligned.apk"
Assert-LastExit "apksigner"

Write-Host ""
Write-Host ("DONE -> {0}" -f "$build\opportunity-radar.apk")
(Get-Item "$build\opportunity-radar.apk").Length
