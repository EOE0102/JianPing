param(
    [string]$Sdk = '',
    [string]$BuildTools = '35.0.0',
    [string]$Platform = 'android-35',
    [ValidateSet('armeabi-v7a','arm64-v8a','x86','x86_64','universal')]
    [string]$WeatherAbi = 'armeabi-v7a'
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

# On a development PC the SDK path can stay in an untracked local.properties.
$localProperties = Join-Path $PSScriptRoot 'local.properties'
if (-not $Sdk -and (Test-Path -LiteralPath $localProperties -PathType Leaf)) {
    foreach ($line in (Get-Content -LiteralPath $localProperties -Encoding UTF8)) {
        if ($line -match '^\s*sdk\.dir\s*=\s*(.+?)\s*$') {
            $Sdk = $Matches[1].Replace('\:',':').Replace('\\','\')
            break
        }
    }
}

if (-not $Sdk) {
    $adb = Get-Command adb.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    $candidates = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)
    if ($adb) { $candidates += (Split-Path (Split-Path $adb.Source -Parent) -Parent) }
    if ($env:LOCALAPPDATA) { $candidates += (Join-Path $env:LOCALAPPDATA 'Android\Sdk') }
    foreach ($candidate in $candidates) {
        if (-not $candidate) { continue }
        if ((Test-Path -LiteralPath (Join-Path $candidate "build-tools\$BuildTools\aapt2.exe")) -and
            (Test-Path -LiteralPath (Join-Path $candidate "platforms\android-19\android.jar")) -and
            (Test-Path -LiteralPath (Join-Path $candidate "platforms\$Platform\android.jar"))) {
            $Sdk = $candidate
            break
        }
    }
    if (-not $Sdk) { throw 'Set ANDROID_HOME or pass -Sdk with the Android SDK directory.' }
}

function Invoke-LiteTool {
    param([string]$Exe, [string[]]$Options)
    & $Exe @Options
    if ($LASTEXITCODE -ne 0) { throw "Tool failed: $Exe ($LASTEXITCODE)" }
}

function Assert-LitePath {
    param([string]$Path)
    $item = Get-Item -LiteralPath $Path -Force
    if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
        throw 'Signing storage must not use a junction or symbolic link.'
    }
}

function Assert-LitePrivate {
    param([string]$Path, [Security.Principal.SecurityIdentifier]$OwnerSid)
    Assert-LitePath $Path
    $acl = Get-Acl -LiteralPath $Path
    foreach ($ace in $acl.GetAccessRules($true, $true, [Security.Principal.SecurityIdentifier])) {
        if ($ace.AccessControlType -eq 'Allow' -and $ace.IdentityReference.Value -ne $OwnerSid.Value) {
            throw 'Signing storage is not user-private. Check its ACL before building.'
        }
    }
}

function Invoke-LiteSigning {
    param([string]$Signer)
    # Keep the release identity separate from other projects and from build artifacts.
    $local = [Environment]::GetFolderPath([Environment+SpecialFolder]::LocalApplicationData)
    if (-not $local) { throw 'Windows LocalApplicationData is not available.' }
    $base = Join-Path $local 'SharpSimpleHomeLite'
    $signing = Join-Path $base 'Signing'
    $sid = [Security.Principal.WindowsIdentity]::GetCurrent().User
    $aliasName = 'simplehomelite'
    $scope = [Security.Cryptography.DataProtectionScope]::CurrentUser
    $secret = $null
    $previous = $env:SHARP_LITE_APK_PASS
    try {
        [IO.Directory]::CreateDirectory($base) | Out-Null
        Assert-LitePath $base
        if (-not (Test-Path -LiteralPath $signing)) {
            # Publish a complete pair in one directory move. Never replace an existing identity.
            $stage = Join-Path $base ('Pending-' + [Guid]::NewGuid().ToString('N'))
            New-Item -Path $stage -ItemType Directory | Out-Null
            $acl = Get-Acl -LiteralPath $stage
            $acl.SetAccessRuleProtection($true, $false)
            $rule = [Security.AccessControl.FileSystemAccessRule]::new(
                $sid, 'FullControl', 'ContainerInherit,ObjectInherit', 'None', 'Allow')
            $acl.AddAccessRule($rule)
            Set-Acl -LiteralPath $stage -AclObject $acl
            Assert-LitePrivate $stage $sid

            $secret = New-Object byte[] 32
            $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
            try { $rng.GetBytes($secret) } finally { $rng.Dispose() }
            $wrapped = [Security.Cryptography.ProtectedData]::Protect($secret, $null, $scope)
            [IO.File]::WriteAllBytes((Join-Path $stage 'password.dpapi'), $wrapped)
            $env:SHARP_LITE_APK_PASS = [Convert]::ToBase64String($secret)
            $newStore = Join-Path $stage 'release.p12'
            Invoke-LiteTool 'keytool' @('-genkeypair','-keystore',$newStore,'-storetype','PKCS12',
                '-alias',$aliasName,'-keyalg','RSA','-keysize','2048','-validity','10000',
                '-dname','CN=Sharp SimpleHomeLite Local Release','-storepass:env','SHARP_LITE_APK_PASS',
                '-keypass:env','SHARP_LITE_APK_PASS','-noprompt')
            $env:SHARP_LITE_APK_PASS = $null
            [Array]::Clear($secret, 0, $secret.Length)
            [IO.Directory]::Move($stage, $signing)
        }

        $store = Join-Path $signing 'release.p12'
        $wrappedFile = Join-Path $signing 'password.dpapi'
        Assert-LitePrivate $signing $sid
        foreach ($file in @($store, $wrappedFile)) {
            if (-not (Test-Path -LiteralPath $file -PathType Leaf)) {
                throw 'Incomplete signing identity. Restore the original pair. No key was replaced.'
            }
            Assert-LitePrivate $file $sid
        }
        $secret = [Security.Cryptography.ProtectedData]::Unprotect(
            [IO.File]::ReadAllBytes($wrappedFile), $null, $scope)
        if ($secret.Length -ne 32) { throw 'Invalid signing credential. No key was replaced.' }
        $env:SHARP_LITE_APK_PASS = [Convert]::ToBase64String($secret)
        Invoke-LiteTool 'java' @('-jar',$Signer,'sign','--ks',$store,'--ks-type','PKCS12',
            '--ks-key-alias',$aliasName,'--ks-pass','env:SHARP_LITE_APK_PASS',
            '--key-pass','env:SHARP_LITE_APK_PASS','--min-sdk-version','19',
            '--v1-signing-enabled','true','--v2-signing-enabled','true',
            '--v3-signing-enabled','false','--v4-signing-enabled','false',
            '--out','SimpleHomeLite.apk','aligned.apk')
    } finally {
        $env:SHARP_LITE_APK_PASS = $previous
        if ($null -ne $secret) { [Array]::Clear($secret, 0, $secret.Length) }
    }
}

$bt = Join-Path $Sdk "build-tools\$BuildTools"
$api19 = Join-Path $Sdk 'platforms\android-19\android.jar'
$resourceJar = Join-Path $Sdk "platforms\$Platform\android.jar"
$signer = Join-Path $bt 'lib\apksigner.jar'
foreach ($file in @($api19,$resourceJar,$signer,"$bt\lib\d8.jar","$bt\aapt2.exe","$bt\aapt.exe","$bt\zipalign.exe")) {
    if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing Android SDK file: $file" }
}

$build = Join-Path $env:TEMP ('SimpleHomeLite-build-' + [Guid]::NewGuid().ToString('N').Substring(0,12))
New-Item -Path $build -ItemType Directory | Out-Null
Write-Output "Build folder: $build"
# Download once, require the pinned digest even for offline rebuilds.
$dependencyDir = Join-Path $PSScriptRoot 'build\deps'
$conscrypt = Join-Path $dependencyDir 'conscrypt-android-2.5.3.aar'
$expected = '551ae4e301c571760d1791e647db6ed1dcb10d34dcae7aa12b67f220f2ce98d1'
if (-not (Test-Path -LiteralPath $conscrypt -PathType Leaf)) {
    $download = Join-Path $build 'conscrypt.aar'
    Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/conscrypt/conscrypt-android/2.5.3/conscrypt-android-2.5.3.aar' -OutFile $download
    if ((Get-FileHash -LiteralPath $download).Hash -ne $expected) { throw 'Unexpected Conscrypt download' }
    New-Item -ItemType Directory -Force -Path $dependencyDir | Out-Null
    Copy-Item -LiteralPath $download -Destination $conscrypt
}
if ((Get-FileHash -LiteralPath $conscrypt).Hash -ne $expected) { throw 'Unexpected Conscrypt archive' }
$abis = if ($WeatherAbi -eq 'universal') { @('armeabi-v7a','arm64-v8a','x86','x86_64') } else { @($WeatherAbi) }
Add-Type -AssemblyName System.IO.Compression.FileSystem
[IO.Compression.ZipFile]::ExtractToDirectory($conscrypt, (Join-Path $build 'tls'))
foreach ($part in @('src','tests','icons','AndroidManifest.xml','assets','LICENSE')) {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot $part) -Destination $build -Recurse
}
Push-Location -LiteralPath $build
try {
    foreach ($dir in @('classes','testclasses','dex','generated')) {
        New-Item -Path $dir -ItemType Directory | Out-Null
    }
    $src = 'src\local\simplehomelite'
    # Check the TV launcher icons against the extracted originals before packaging.
    $icons = @(Get-Content -LiteralPath 'icons\originals.json' -Raw | ConvertFrom-Json)
    if ($icons.Count -ne 3) {throw 'Expected three original icons.'}
    $resourceDir = Join-Path $build 'res\drawable-nodpi'
    New-Item -ItemType Directory -Path $resourceDir -Force | Out-Null
    for ($i = 0; $i -lt 3; ++$i) {
        $fileName = "app$i.png"
        $image = Join-Path 'icons' $fileName
        if ($icons[$i].file -ne $fileName -or (Get-FileHash -LiteralPath $image -Algorithm SHA256).Hash -ne $icons[$i].sha256) {
            throw "Original icon missing or changed: $fileName"
        }
        Copy-Item -LiteralPath $image -Destination $resourceDir
    }
    Copy-Item -LiteralPath LICENSE -Destination assets\LICENSE.txt
    if (-not (Test-Path -LiteralPath 'assets\Conscrypt-NOTICES.txt' -PathType Leaf)) { throw 'Missing TLS notices' }
    # Plain JVM classes support layout and logic tests without an Android runtime.
    $models = @(Get-ChildItem -LiteralPath $src -Filter '*.java' -File | Where-Object {
        $_.Name -ne 'WeatherHttps.java' -and
        !(Select-String -LiteralPath $_.FullName -Pattern '^import (android|org\.json)\.' -Quiet)
    } | Sort-Object Name | ForEach-Object FullName)
    $tests = @(Get-ChildItem -Path 'tests\local\simplehomelite\*.java' -File | Sort-Object Name | ForEach-Object FullName)
    Invoke-LiteTool 'javac' (@('-encoding','UTF-8','-d','testclasses') + $models + $tests)
    $checks = @($tests | Where-Object { $_ -like '*Test.java' } | ForEach-Object { [IO.Path]::GetFileNameWithoutExtension($_) })
    foreach ($test in ($checks + @('LakeArt','Preview'))) {
        Invoke-LiteTool 'java' @('-Djava.awt.headless=true','-ea','-cp','testclasses',"local.simplehomelite.$test")
    }

    # Keep the byte-exact artwork isolated from normal aapt2 PNG optimisation.
    $pinnedDir = Join-Path $build 'pinned\drawable-nodpi'
    New-Item -ItemType Directory -Path $pinnedDir -Force | Out-Null
    foreach ($fileName in @('app0.png','app1.png','app2.png')) {
        Move-Item -LiteralPath (Join-Path $resourceDir $fileName) -Destination $pinnedDir
    }
    Invoke-LiteTool "$bt\aapt2.exe" @('compile','--dir','res','-o','res.zip')
    Invoke-LiteTool "$bt\aapt2.exe" @('compile','--no-crunch','--dir','pinned','-o','pinned.zip')
    Invoke-LiteTool "$bt\aapt2.exe" @('link','-o','base.apk','-I',$resourceJar,
        '-A','assets','--manifest','AndroidManifest.xml','--java','generated','res.zip','pinned.zip')
    $androidSources = @(Get-ChildItem -Path "$src\*.java",'generated\local\simplehomelite\*.java' -File |
        Where-Object Name -ne 'DragonArt.java' | Sort-Object FullName | ForEach-Object FullName)
    # Only resources may reference newer manifest attributes. Java must compile against KitKat.
    Invoke-LiteTool 'javac' (@('-encoding','UTF-8','-source','8','-target','8','-Xlint:-options',
        '-bootclasspath',$api19,'-classpath','tls\classes.jar','-g:none','-d','classes') + $androidSources)
    Invoke-LiteTool 'jar' @('cf','program.jar','-C','classes','.')
    Invoke-LiteTool 'java' @('-cp',"$bt\lib\d8.jar",'com.android.tools.r8.D8','--release',
        '--min-api','19','--lib',$api19,'--output','dex','program.jar','tls\classes.jar')

    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $archive = [IO.Compression.ZipFile]::Open((Join-Path $build 'base.apk'), [IO.Compression.ZipArchiveMode]::Update)
    try {
        $entry = [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $archive, (Join-Path $build 'dex\classes.dex'), 'classes.dex')
        $entry.LastWriteTime = [DateTimeOffset]::new(2000,1,1,0,0,0,[TimeSpan]::Zero)
        foreach ($abi in $abis) {
            $native = [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $archive, (Join-Path $build "tls\jni\$abi\libconscrypt_jni.so"), "lib/$abi/libconscrypt_jni.so")
            $native.LastWriteTime = $entry.LastWriteTime
        }
    } finally { $archive.Dispose() }
    Invoke-LiteTool "$bt\zipalign.exe" @('-f','4','base.apk','aligned.apk')
    $info = @(Invoke-LiteTool "$bt\aapt.exe" @('dump','badging','aligned.apk'))
    if (-not ($info -match "^package: name='local\.simplehomelite'") -or
        -not ($info -match "^sdkVersion:'19'") -or -not ($info -match "^targetSdkVersion:'28'")) {
        throw 'Unexpected package name or SDK levels. Signing skipped.'
    }
    Invoke-LiteSigning $signer
    Invoke-LiteTool 'java' @('-jar',$signer,'verify','--verbose','--min-sdk-version','19',
        '--max-sdk-version','19','SimpleHomeLite.apk')
    Invoke-LiteTool 'java' @('-jar',$signer,'verify','--verbose','--print-certs',
        '--min-sdk-version','19','SimpleHomeLite.apk')
    Invoke-LiteTool "$bt\zipalign.exe" @('-c','4','SimpleHomeLite.apk')
    Invoke-LiteTool "$bt\aapt.exe" @('dump','badging','SimpleHomeLite.apk')
    Invoke-LiteTool "$bt\aapt.exe" @('dump','permissions','SimpleHomeLite.apk')
    Get-FileHash -Algorithm SHA256 -LiteralPath (Join-Path $build 'SimpleHomeLite.apk') | Format-List
} finally {
    Pop-Location
}
