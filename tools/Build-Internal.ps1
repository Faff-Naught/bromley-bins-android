# On Windows, run with -CreateUploadKey once for a new Play app.
# Keys live outside the checkout. The password is encrypted for the current Windows user.
[CmdletBinding()]
param([switch]$CreateUploadKey)
$ErrorActionPreference = 'Stop'
if ($env:OS -ne 'Windows_NT') { throw 'Use Windows for this DPAPI-backed workflow.' }
$folder = Join-Path $HOME '.android\bromley-bins-upload'
$store = Join-Path $folder 'upload.p12'
$secret = Join-Path $folder 'password.dpapi'
$alias = 'bromley-bins-upload'
$names = 'BROMLEY_STORE_FILE','BROMLEY_KEY_ALIAS','BROMLEY_KEY_PASSWORD','BROMLEY_STORE_PASSWORD'
foreach ($name in $names) {
    if ([Environment]::GetEnvironmentVariable($name)) {
        throw 'Signing variables are already set. Run Gradle directly to use those credentials.'
    }
}
Push-Location (Join-Path $PSScriptRoot '..')
try {
    if ($CreateUploadKey) {
        if (Test-Path -LiteralPath $folder) { throw "Refusing to replace existing credentials in $folder." }
        New-Item -ItemType Directory -Path $folder | Out-Null
        $bytes = New-Object byte[] 32
        $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
        try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
        $env:BROMLEY_STORE_PASSWORD = [Convert]::ToBase64String($bytes)
        [Array]::Clear($bytes, 0, $bytes.Length)
        ConvertTo-SecureString $env:BROMLEY_STORE_PASSWORD -AsPlainText -Force |
            ConvertFrom-SecureString | Set-Content -LiteralPath $secret -Encoding ASCII
        & keytool -genkeypair -keystore $store -storetype PKCS12 -alias $alias -dname 'CN=Bromley Bins Upload' -keyalg RSA -keysize 3072 -validity 10000 -storepass:env BROMLEY_STORE_PASSWORD
        if ($LASTEXITCODE) { throw 'Could not generate the upload key.' }
    }
    if (!(Test-Path -LiteralPath $store) -or !(Test-Path -LiteralPath $secret)) {
        throw 'Upload credentials missing. Restore the existing key for this app, or use -CreateUploadKey for a new app.'
    }
    $protected = Get-Content -LiteralPath $secret | ConvertTo-SecureString
    $env:BROMLEY_STORE_PASSWORD = [Net.NetworkCredential]::new('', $protected).Password
    $env:BROMLEY_KEY_PASSWORD = $env:BROMLEY_STORE_PASSWORD
    $env:BROMLEY_STORE_FILE = $store
    $env:BROMLEY_KEY_ALIAS = $alias
    & .\gradlew.bat --no-daemon --no-configuration-cache --console=plain :app:bundleRelease :app:assembleRelease :app:testReleaseUnitTest :app:lintRelease
    if ($LASTEXITCODE) { throw 'Release build or checks failed.' }
    $bundle = 'app\build\outputs\bundle\release\app-release.aab'
    $verification = & jarsigner '-J-Duser.language=en' -verify -strict -keystore $store -storetype PKCS12 -storepass:env BROMLEY_STORE_PASSWORD $bundle $alias
    if ($LASTEXITCODE -or !($verification -match 'jar verified\.') -or ($verification -match 'unsigned entries|not signed by')) {
        throw "Upload signature verification failed. $verification"
    }
    Get-FileHash -LiteralPath $bundle -Algorithm SHA256 | Format-List
} finally {
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name, $null, 'Process') }
    Pop-Location
}
