# E2E: PARCEL_READY + PARCEL_RETURNED (team2 -> team4 -> team6)
#
# Pelny flow produkcyjny:
#   1. POST team2/orders
#   2. POST team4/v1/c/apaches/{id}           (rezerwacja)
#   3. PATCH team4/v1/c/apaches/{id}          -> PARCEL_READY
#   4. GET  team6/orders/{id}/history         (weryfikacja READY)
#   5. POST team4/v1/c/apaches/{id}/lockers   -> PARCEL_RETURNED
#   6. GET  team6/orders/{id}/history         (weryfikacja RETURNED)
#
# Uzycie (produkcja):
#   .\scripts\e2e-events.ps1
#   .\scripts\e2e-events.ps1 -Environment prod -ApacheId PCMSMJ
#
# Opcjonalnie localhost (tylko jesli masz lokalny backend):
#   .\scripts\e2e-events.ps1 -Environment local
#
# Target prod: https://team4.cyber-parcel.de (Scalar: /scalar.html)
#
# Wymaga: curl.exe, token kuriera (auto: scripts/e2e-fetch-token.ps1)

[CmdletBinding()]
param(
    [ValidateSet("prod", "local")]
    [string]$Environment = "prod",

    [string]$ApacheId = "PCMSMJ",
    [string]$SourceApachId = "ZDCO2G",
    [string]$ReceiverId = "1fbe634c-7ffb-47c9-b3e1-95da86d675e4",

    [string]$CourierUsername = "bruno_all_roles",
    [string]$CourierPassword = "12345",
    [string]$ReceiverUsername = "mikola187",
    [string]$ReceiverPassword = "12345",

    [switch]$SkipLocalApacheSeed,

    # Pomin POST team2 — uzyj istniejacego zamowienia (np. ponowny przebieg)
    [string]$OrderId = "",
    [string]$PackageId = ""
)

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
$Team2Base = "https://team2.cyber-parcel.de"
$Team6Base = "https://team6.cyber-parcel.de"
$Team4Base = switch ($Environment) {
    "local" { if ($env:APACHES_API_URL) { $env:APACHES_API_URL.TrimEnd("/") } else { "http://localhost:8080" } }
    "prod"  { "https://team4.cyber-parcel.de" }
}

$script:Passed = 0
$script:Failed = 0
$script:OrderId = $null
$script:PackageId = $null
$script:Team2PreSynced = $false

function Write-Step([string]$Message) {
    Write-Host ""
    Write-Host "== $Message ==" -ForegroundColor Cyan
}

function Write-Pass([string]$Message) {
    $script:Passed++
    Write-Host "[PASS] $Message" -ForegroundColor Green
}

function Write-Fail([string]$Message) {
    $script:Failed++
    Write-Host "[FAIL] $Message" -ForegroundColor Red
}

function Invoke-CurlJson {
    param(
        [Parameter(Mandatory)][string]$Method,
        [Parameter(Mandatory)][string]$Uri,
        [string]$Token = $null,
        $Body = $null,
        [int]$TimeoutSec = 60
    )

    $tmpBody = $null
    $args = @(
        "-s", "-S",
        "--max-time", $TimeoutSec,
        "-w", "`n__HTTP__%{http_code}",
        "-X", $Method,
        "-H", "Accept: application/json"
    )

    if ($Token) {
        $args += @("-H", "Authorization: Bearer $Token")
    }

    if ($null -ne $Body) {
        $tmpBody = Join-Path $env:TEMP "e2e-$([Guid]::NewGuid().ToString('N')).json"
        if ($Body -is [string]) {
            [System.IO.File]::WriteAllText($tmpBody, $Body)
        }
        else {
            ($Body | ConvertTo-Json -Depth 10 -Compress) | Set-Content -Path $tmpBody -Encoding UTF8 -NoNewline
        }
        $args += @("-H", "Content-Type: application/json", "--data-binary", "@$tmpBody")
    }

    $args += $Uri

    try {
        $raw = & curl.exe @args 2>&1 | Out-String
    }
    finally {
        if ($tmpBody -and (Test-Path $tmpBody)) { Remove-Item $tmpBody -Force }
    }

    if ($raw -match "`n__HTTP__(\d+)\s*$") {
        $status = [int]$Matches[1]
        $content = ($raw -replace "`n__HTTP__\d+\s*$", "").Trim()
    }
    else {
        throw "Brak odpowiedzi HTTP z $Uri : $raw"
    }

    $parsed = $null
    if ($content) {
        try { $parsed = $content | ConvertFrom-Json } catch { $parsed = $content }
    }

    return @{
        StatusCode = $status
        Body       = $parsed
        Raw        = $content
    }
}

function Get-CourierToken {
    return (& (Join-Path $PSScriptRoot "e2e-fetch-token.ps1") `
        -Username $CourierUsername -Password $CourierPassword -PassThru).Trim()
}

function Get-ReceiverToken {
    return (& (Join-Path $PSScriptRoot "e2e-fetch-token.ps1") `
        -Username $ReceiverUsername -Password $ReceiverPassword -PassThru).Trim()
}

function Assert-Status {
    param(
        [hashtable]$Response,
        [int[]]$Expected,
        [string]$StepName
    )
    if ($Response.StatusCode -in $Expected) {
        Write-Pass "$StepName -> HTTP $($Response.StatusCode)"
        return $true
    }
    Write-Fail "$StepName -> HTTP $($Response.StatusCode), body: $($Response.Raw)"
    return $false
}

function Get-Team6History {
    param(
        [Parameter(Mandatory)][string]$OrderId,
        [Parameter(Mandatory)][string]$UserToken
    )
    return Invoke-CurlJson -Method GET -Uri "$Team6Base/orders/$OrderId/history" -Token $UserToken
}

function Test-EventInHistory {
    param(
        [Parameter(Mandatory)]$HistoryBody,
        [Parameter(Mandatory)][string]$EventType,
        [Parameter(Mandatory)][string]$OrderId
    )

    if ($null -eq $HistoryBody) { return $false }

    $events = @($HistoryBody)
    $match = $events | Where-Object {
        $_.eventType -eq $EventType -and $_.orderId -eq $OrderId
    }
    return ($null -ne $match -and @($match).Count -gt 0)
}

function Assert-ClientServiceConfigured {
    if ($Environment -ne "local") { return }

    $containerName = "apaches-app-1"
    $lines = @(docker inspect $containerName --format "{{range .Config.Env}}{{println .}}{{end}}" 2>$null)
    if (-not $lines -or $lines.Count -eq 0) {
        Write-Fail "Kontener $containerName nie dziala. Uruchom: docker compose up -d"
        exit 1
    }

    $hasId = @($lines | Where-Object { $_ -match "^RT_CLIENT_SERVICE_ID=.+$" }).Count -gt 0
    $hasSecret = @($lines | Where-Object { $_ -match "^RT_CLIENT_SERVICE_SECRET=.+$" }).Count -gt 0
    if ($hasId -and $hasSecret) {
        Write-Pass "RT_CLIENT_SERVICE_ID/SECRET skonfigurowane w kontenerze"
        return
    }

    Write-Fail "Brak RT_CLIENT_SERVICE_ID lub RT_CLIENT_SERVICE_SECRET w kontenerze $containerName"
    Write-Host "  `$env:RT_CLIENT_SERVICE_ID = 'team4-service'" -ForegroundColor Yellow
    Write-Host "  `$env:RT_CLIENT_SERVICE_SECRET = '<secret>'" -ForegroundColor Yellow
    Write-Host "  docker compose up -d --build" -ForegroundColor Yellow
    exit 1
}

function Ensure-LocalApache {
    if ($SkipLocalApacheSeed) { return }
    Write-Step "Lokalny seed apache ($ApacheId)"
    $env:APACHES_API_URL = $Team4Base
    & (Join-Path $PSScriptRoot "seed\gen_apaches.ps1") | Out-Null
    Write-Host "Seed apache zakonczony." -ForegroundColor DarkGray
}

function Test-ApacheExistsOnProd {
    Write-Step "Sprawdzam apache $ApacheId na $Team4Base"
    $r = Invoke-CurlJson -Method GET -Uri "$Team4Base/v1/apaches"
    if ($r.StatusCode -ne 200) {
        Write-Fail "GET /v1/apaches -> HTTP $($r.StatusCode)"
        return $false
    }
    $list = @($r.Body)
    $found = $list | Where-Object { ($_.apache_id -eq $ApacheId) -or ($_.id -eq $ApacheId) }
    if ($found) {
        Write-Pass "Apache $ApacheId istnieje na $Environment"
        return $true
    }
    $ids = ($list | ForEach-Object { if ($_.apache_id) { $_.apache_id } else { $_.id } }) -join ", "
    Write-Fail "Apache $ApacheId nie znaleziony. Dostepne (probka): $ids"
    return $false
}

# --- main ---

Write-Host ""
Write-Host "CyberParcel E2E - PARCEL_READY + PARCEL_RETURNED" -ForegroundColor Cyan
Write-Host "Srodowisko: $Environment  team4=$Team4Base  apache=$ApacheId"
Write-Host ""

if ($Environment -eq "local") {
    Assert-ClientServiceConfigured
}

Write-Step "Health team4"
$health = Invoke-CurlJson -Method GET -Uri "$Team4Base/actuator/health"
if (-not (Assert-Status $health @(200) "GET /actuator/health")) { exit 1 }
if ($health.Body.status -ne "UP") {
    Write-Fail "Health status != UP: $($health.Raw)"
    exit 1
}
Write-Pass "Aplikacja UP"

Write-Step "Tokeny OAuth"
$courierToken = Get-CourierToken
Write-Pass "Token kuriera ($CourierUsername)"

$receiverToken = Get-ReceiverToken
Write-Pass "Token odbiorcy ($ReceiverUsername)"

if ($Environment -eq "local") {
    $env:APACHES_TOKEN = $courierToken
    Ensure-LocalApache
}
else {
    if (-not (Test-ApacheExistsOnProd)) { exit 1 }
}

if ($OrderId -and $PackageId) {
    Write-Step "Krok 1 - pomijam team2 (podane OrderId/PackageId)"
    $script:OrderId = $OrderId
    $script:PackageId = $PackageId
    Write-Host "  order_id   = $script:OrderId" -ForegroundColor DarkGray
    Write-Host "  package_id = $script:PackageId" -ForegroundColor DarkGray
}
else {
    Write-Step "Krok 1 - POST team2/orders"
    $orderBody = @{
        sender_id       = "usr_a"
        receiver_id     = $ReceiverId
        source_apach_id = $SourceApachId
        dest_apach_id   = $ApacheId
        packages        = @(@{
            weight_grams = 500
            dimensions   = @{ width_mm = 100; height_mm = 50; depth_mm = 200 }
            description  = "e2e-events $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"
        })
    }
    $t2Create = Invoke-CurlJson -Method POST -Uri "$Team2Base/orders" -Token $courierToken -Body $orderBody
    if (-not (Assert-Status $t2Create @(200, 201) "POST team2/orders")) { exit 1 }

    $script:OrderId = $t2Create.Body.id
    $script:PackageId = $t2Create.Body.packages[0].id
    if (-not $script:OrderId -or -not $script:PackageId) {
        Write-Fail "Brak id zamowienia lub paczki w odpowiedzi team2: $($t2Create.Raw)"
        exit 1
    }
    Write-Host "  order_id   = $script:OrderId" -ForegroundColor DarkGray
    Write-Host "  package_id = $script:PackageId" -ForegroundColor DarkGray
}

Write-Step "Krok 2 - POST incoming-reservations (dest)"
$reservationBody = @{
    order_id = $script:OrderId
    packages = @(@{
        package_id = $script:PackageId
        dimensions = @{ height_mm = 150; width_mm = 150; depth_mm = 150 }
    })
}
$r0 = Invoke-CurlJson -Method POST -Uri "$Team4Base/v1/u/apaches/$ApacheId/incoming-reservations" -Token $courierToken -Body $reservationBody
if ($r0.StatusCode -eq 201) {
    Write-Pass "POST incoming-reservations -> HTTP 201"
}
elseif ($r0.StatusCode -eq 409 -and $r0.Raw -match "already exists") {
    Write-Host "[WARN] incoming-reservations -> HTTP 409 (team2 juz utworzyl zamowienie w team4)" -ForegroundColor Yellow
    $script:Team2PreSynced = $true
}
else {
    Write-Fail "POST incoming-reservations -> HTTP $($r0.StatusCode), body: $($r0.Raw)"
    exit 1
}

Write-Step "Krok 3 - POST otwarcie skrytek (kurier)"
$deliverBody = @{
    order_id = $script:OrderId
    packages = @(@{
        package_id = $script:PackageId
        dimensions = @{ height_mm = 150; width_mm = 150; depth_mm = 150 }
    })
}
$r1 = Invoke-CurlJson -Method POST -Uri "$Team4Base/v1/c/apaches/$ApacheId" -Token $courierToken -Body $deliverBody
if (-not (Assert-Status $r1 @(200) "POST /v1/c/apaches/$ApacheId")) { exit 1 }

Write-Step "Krok 4 - PATCH potwierdzenie dostawy -> PARCEL_READY"
$confirmBody = @{ order_id = $script:OrderId }
$r2 = Invoke-CurlJson -Method PATCH -Uri "$Team4Base/v1/c/apaches/$ApacheId" -Token $courierToken -Body $confirmBody
if (-not (Assert-Status $r2 @(200) "PATCH /v1/c/apaches/$ApacheId")) {
    if ($script:Team2PreSynced -and $r2.StatusCode -eq 409) {
        Write-Host ""
        Write-Host "PROBLEM INTEGRACJI team2 -> team4:" -ForegroundColor Yellow
        Write-Host "  team2 tworzy zamowienie w team4 zanim zadzwoni kurier." -ForegroundColor Yellow
        Write-Host "  Rekord w team4 ma zly typ (nie INCOMING) — PATCH i eventy nie zadzialaja." -ForegroundColor Yellow
        Write-Host "  Do naprawy po stronie team2 (sync) lub team4 (przyjecie zamowienia kuriera)." -ForegroundColor Yellow
    }
    exit 1
}
if (-not $r2.Body.deadline) {
    Write-Fail "Brak deadline w odpowiedzi PATCH"
}
else {
    Write-Pass "Deadline ustawiony: $($r2.Body.deadline)"
}

Start-Sleep -Seconds 2

Write-Step "Krok 5 - Weryfikacja PARCEL_READY (team6 history)"
$histReady = Get-Team6History -OrderId $script:OrderId -UserToken $receiverToken
if (-not (Assert-Status $histReady @(200) "GET team6/orders/.../history (po READY)")) { exit 1 }

if (Test-EventInHistory -HistoryBody $histReady.Body -EventType "PARCEL_READY" -OrderId $script:OrderId) {
    Write-Pass "PARCEL_READY widoczny w historii team6"
}
else {
    Write-Fail "PARCEL_READY brak w historii: $($histReady.Raw)"
    exit 1
}

Write-Step "Krok 6 - POST force open -> PARCEL_RETURNED"
$r3 = Invoke-CurlJson -Method POST -Uri "$Team4Base/v1/c/apaches/$ApacheId/lockers" -Token $courierToken -Body $confirmBody
if (-not (Assert-Status $r3 @(200) "POST /v1/c/apaches/$ApacheId/lockers")) { exit 1 }

Start-Sleep -Seconds 2

Write-Step "Krok 7 - Weryfikacja PARCEL_RETURNED (team6 history)"
$histFinal = Get-Team6History -OrderId $script:OrderId -UserToken $receiverToken
if (-not (Assert-Status $histFinal @(200) "GET team6/orders/.../history (po RETURNED)")) { exit 1 }

$hasReady = Test-EventInHistory -HistoryBody $histFinal.Body -EventType "PARCEL_READY" -OrderId $script:OrderId
$hasReturned = Test-EventInHistory -HistoryBody $histFinal.Body -EventType "PARCEL_RETURNED" -OrderId $script:OrderId

if ($hasReady) { Write-Pass "PARCEL_READY nadal w historii" } else { Write-Fail "PARCEL_READY zniknal z historii" }
if ($hasReturned) { Write-Pass "PARCEL_RETURNED widoczny w historii team6" } else { Write-Fail "PARCEL_RETURNED brak w historii: $($histFinal.Raw)" }

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host " Podsumowanie E2E" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Srodowisko : $Environment ($Team4Base)"
Write-Host "  Apache     : $ApacheId"
Write-Host "  Order ID   : $script:OrderId"
Write-Host "  Package ID : $script:PackageId"
Write-Host "  PASS       : $script:Passed"
Write-Host "  FAIL       : $script:Failed"
Write-Host ""
Write-Host " Historia team6:" -ForegroundColor DarkGray
$histFinal.Body | ConvertTo-Json -Depth 5 | Write-Host

if ($script:Failed -gt 0 -or -not $hasReturned) {
    Write-Host "WYNIK: FAILED" -ForegroundColor Red
    exit 1
}

Write-Host "WYNIK: OK - PARCEL_READY i PARCEL_RETURNED potwierdzone" -ForegroundColor Green
exit 0
