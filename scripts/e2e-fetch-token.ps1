# Pobiera token uzytkownika Keycloak (Authorization Code, client team6-app).
#
# Uzycie:
#   .\scripts\e2e-fetch-token.ps1                          # bruno -> .bruno-all.token
#   .\scripts\e2e-fetch-token.ps1 -PassThru                 # token na stdout
#   .\scripts\e2e-fetch-token.ps1 -Username mikola187 -PassThru

param(
    [string]$Username = "bruno_all_roles",
    [string]$Password = "12345",
    [switch]$PassThru,
    [string]$OutputFile = ""
)

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
if (-not $OutputFile) {
    $OutputFile = Join-Path $RepoRoot ".bruno-all.token"
}

$jar = Join-Path $env:TEMP "e2e-kc-$Username.jar"
$html = Join-Path $env:TEMP "e2e-kc-$Username.html"
$hdr = Join-Path $env:TEMP "e2e-kc-$Username.hdr"
Remove-Item $jar, $html, $hdr -ErrorAction SilentlyContinue

$authUrl = "https://team5-kc.cyber-parcel.de/realms/cyber-parcel/protocol/openid-connect/auth?client_id=team6-app&redirect_uri=http%3A%2F%2Flocalhost&response_type=code&scope=openid%20email%20profile"

curl.exe -s -S -c $jar -b $jar -o $html $authUrl
if (-not (Test-Path $html)) {
    throw "Keycloak auth page not saved (curl failed)"
}

$raw = Get-Content $html -Raw
$m = [regex]::Match($raw, 'action="([^"]*)"')
if (-not $m.Success) { throw "No login form in Keycloak response" }
$action = $m.Groups[1].Value -replace '&amp;', '&'

curl.exe -s -S -D $hdr -o NUL -c $jar -b $jar -X POST $action `
    --data-urlencode "username=$Username" `
    --data-urlencode "password=$Password" `
    -d "credentialId=" --max-redirs 0 | Out-Null

$locLine = Select-String -Path $hdr -Pattern '^Location:' | Select-Object -First 1
if (-not $locLine -or $locLine.Line -notmatch 'code=([^&\s]+)') {
    throw "No auth code for $Username (bad password or login failed)"
}
$code = $Matches[1]

$tokJson = curl.exe -s -S -X POST "https://team5-kc.cyber-parcel.de/realms/cyber-parcel/protocol/openid-connect/token" `
    -H "Content-Type: application/x-www-form-urlencoded" `
    --data-urlencode "grant_type=authorization_code" `
    --data-urlencode "client_id=team6-app" `
    --data-urlencode "redirect_uri=http://localhost" `
    --data-urlencode "code=$code"

$access = ($tokJson | ConvertFrom-Json).access_token
if (-not $access) { throw "Empty access_token from Keycloak" }

if ($PassThru) {
    Write-Output $access
}
else {
    $access | Set-Content $OutputFile -NoNewline
    Write-Output "USER_TOKEN_OK"
}
