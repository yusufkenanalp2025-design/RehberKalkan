$ErrorActionPreference = "Stop"

$ProjectDir = "C:\Users\yusuf\.gemini\antigravity\scratch\RehberKalkan"
$SdkDir     = "$env:LOCALAPPDATA\Android\Sdk"
$BuildTools = "$SdkDir\build-tools\36.0.0"
$AndroidJar = "$SdkDir\platforms\android-37.0\android.jar"

$Aapt2      = "$BuildTools\aapt2.exe"
$D8         = "$BuildTools\d8.bat"
$ZipAlign   = "$BuildTools\zipalign.exe"
$ApkSigner  = "$BuildTools\apksigner.bat"

$BuildDir   = "$ProjectDir\build"
$GenDir     = "$BuildDir\gen"
$ObjDir     = "$BuildDir\obj"
$ResFlatDir = "$BuildDir\res_flat"
$DexDir     = "$BuildDir\dex"
$OutDir     = "$ProjectDir\out"

if (Test-Path $BuildDir) { Remove-Item -Recurse -Force $BuildDir }
New-Item -ItemType Directory -Force -Path $GenDir, $ObjDir, $ResFlatDir, $DexDir, $OutDir | Out-Null

Write-Host "[1/6] Compiling resources with aapt2..."
& $Aapt2 compile --dir "$ProjectDir\res" -o "$ResFlatDir\resources.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "[2/6] Linking resources and generating R.java..."
$UnsignedApk = "$BuildDir\unsigned.apk"
& $Aapt2 link `
    -o $UnsignedApk `
    -I $AndroidJar `
    --manifest "$ProjectDir\AndroidManifest.xml" `
    --java $GenDir `
    --min-sdk-version 29 `
    --target-sdk-version 35 `
    "$ResFlatDir\resources.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/6] Compiling Java sources..."
$JavaFiles = @(
    Get-ChildItem -Path $GenDir -Filter *.java -Recurse | ForEach-Object { $_.FullName }
    Get-ChildItem -Path "$ProjectDir\src" -Filter *.java -Recurse | ForEach-Object { $_.FullName }
)
& javac --release 11 -encoding UTF-8 -classpath $AndroidJar -d $ObjDir @JavaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/6] Converting bytecode to DEX with d8..."
$ClassFiles = Get-ChildItem -Path $ObjDir -Filter *.class -Recurse | ForEach-Object { $_.FullName }
& $D8 --min-api 29 --lib $AndroidJar --output $DexDir @ClassFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "[5/6] Packaging classes.dex and aligning APK..."
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$Zip = [System.IO.Compression.ZipFile]::Open($UnsignedApk, [System.IO.Compression.ZipArchiveMode]::Update)
try {
    $Existing = $Zip.GetEntry("classes.dex")
    if ($Existing) { $Existing.Delete() }
    [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($Zip, "$DexDir\classes.dex", "classes.dex", [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
} finally {
    $Zip.Dispose()
}

$AlignedApk = "$BuildDir\aligned.apk"
& $ZipAlign -p -f 4 $UnsignedApk $AlignedApk
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] Signing APK..."
$KsPass = if ($env:KEYSTORE_PASSWORD) { $env:KEYSTORE_PASSWORD } else { "changeit" }
$KeyPass = if ($env:KEY_PASSWORD) { $env:KEY_PASSWORD } else { $KsPass }
$Keystore = "$ProjectDir\rehberkalkan.keystore"
if (-not (Test-Path $Keystore)) {
    & keytool -genkeypair -v `
        -keystore $Keystore `
        -alias rehberkalkan `
        -keyalg RSA `
        -keysize 2048 `
        -validity 10000 `
        -storepass "$KsPass" `
        -keypass "$KeyPass" `
        -dname "CN=Rehber Kalkan, OU=Personal, O=Yusuf, L=TR, S=TR, C=TR"
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
}

$FinalApk = "$OutDir\RehberKalkani-v1.0.apk"
& $ApkSigner sign `
    --ks $Keystore `
    --ks-key-alias rehberkalkan `
    --ks-pass "pass:$KsPass" `
    --key-pass "pass:$KeyPass" `
    --out $FinalApk `
    $AlignedApk
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }

Write-Host "=== Verifying APK ==="
& $ApkSigner verify --verbose $FinalApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }

$Info = Get-Item $FinalApk
Write-Host "SUCCESS! APK built at: $($Info.FullName) ($($Info.Length) bytes)"
