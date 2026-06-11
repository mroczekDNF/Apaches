# E2E: team2 order + incoming-reservations (mikola187)
param(
    [string]$ReceiverUsername = "mikola187",
    [string]$ReceiverPassword = "12345",
    [string]$ReceiverId = "1fbe634c-7ffb-47c9-b3e1-95da86d675e4",
    [string]$ApacheId = "PCMSMJ",
    [string]$SourceApachId = "ZDCO2G",
    [string]$Team2Base = "https://team2.cyber-parcel.de",
    [string]$Team4Base = "https://team4.cyber-parcel.de",
    [string]$Team6Base = "https://team6.cyber-parcel.de",
    [switch]$SkipTeam2Create,
    [string]$OrderId = "",
    [string]$PackageId = ""
)

$ErrorActionPreference = "Stop"

function Invoke-Api {
    param([string]$Method, [string]$Uri, [string]$Token, $Body = $null)
    $args = @("-s", "-S", "-w", "`n__HTTP__%{http_code}", "-X", $Method, "-H", "Accept: application/json")
    if ($Token) { $args += @("-H", "Authorization: Bearer $Token") }
    $tmp = $null
    if ($null -ne $Body) {
        $tmp = Join-Path $env:TEMP "e2e-$([Guid]::NewGuid().ToString('N')).json"
        ($Body | ConvertTo-Json -Depth 10 -Compress) | Set-Content $tmp -Encoding UTF8
        $args += @("-H", "Content-Type: application/json", "--data-binary", "@$tmp")
    }
    $args += $Uri
    try { $raw = & curl.exe @args 2>&1 | Out-String }
    finally { if ($tmp) { Remove-Item $tmp -Force -ErrorAction SilentlyContinue } }
    $status = if ($raw -match "`n__HTTP__(\d+)") { [int]$Matches[1] } else { 0 }
    $content = ($raw -replace "`n__HTTP__\d+\s*$", "").Trim()
    $parsed = $null
    if ($content) { try { $parsed = $content | ConvertFrom-Json } catch { $parsed = $content } }
    return @{ StatusCode = $status; Body = $parsed; Raw = $content }
}

Write-Host "`n== Token mikola187 ==" -ForegroundColor Cyan
$userToken = (& "$PSScriptRoot\e2e-fetch-token.ps1" -Username $ReceiverUsername -Password $ReceiverPassword -PassThru).Trim()
$courierToken = (& "$PSScriptRoot\e2e-fetch-token.ps1" -Username "bruno_all_roles" -Password "12345" -PassThru).Trim()

if (-not $SkipTeam2Create -and -not $OrderId) {
    Write-Host "`n== POST team2/orders ==" -ForegroundColor Cyan
    $orderBody = @{
        sender_id       = "usr_a"
        receiver_id     = $ReceiverId
        source_apach_id = $SourceApachId
        dest_apach_id   = $ApacheId
        packages        = @(@{
            weight_grams = 500
            dimensions   = @{ width_mm = 100; height_mm = 50; depth_mm = 200 }
            description  = "mikola187 e2e $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"
        })
    }
    $t2 = Invoke-Api POST "$Team2Base/orders" $userToken $orderBody
    Write-Host "HTTP $($t2.StatusCode): $($t2.Raw)"
    if ($t2.StatusCode -in 200, 201) {
        $OrderId = $t2.Body.id
        $PackageId = $t2.Body.packages[0].id
    }
    else {
        Write-Host "Tworzenie w team2 nieudane - uzywam ostatniego zamowienia mikola187" -ForegroundColor Yellow
        $list = Invoke-Api GET "$Team2Base/orders?receiver_id=$ReceiverId" $userToken
        if ($list.StatusCode -ne 200) { throw "GET team2/orders failed: $($list.Raw)" }
        $latest = @($list.Body) | Select-Object -First 1
        $OrderId = $latest.id
        $PackageId = $latest.packages[0].id
        Write-Host "Fallback order_id=$OrderId package_id=$PackageId"
    }
}

Write-Host "`norder_id   = $OrderId"
Write-Host "package_id = $PackageId"

Write-Host "`n== POST incoming-reservations (team4) ==" -ForegroundColor Cyan
$resBody = @{
    order_id = $OrderId
    packages = @(@{
        package_id = $PackageId
        dimensions = @{ height_mm = 150; width_mm = 150; depth_mm = 150 }
    })
}
$rIn = Invoke-Api POST "$Team4Base/v1/u/apaches/$ApacheId/incoming-reservations" $userToken $resBody
Write-Host "HTTP $($rIn.StatusCode): $($rIn.Raw)"

if ($rIn.StatusCode -eq 409) {
    Write-Host "409 - zamowienie juz istnieje w team4, kontynuuje kurierem..." -ForegroundColor Yellow
}
elseif ($rIn.StatusCode -ne 201) {
    exit 1
}

# Na prod (stary kod) kurier osobno; na nowym branchu incoming juz robi pipeline
Write-Host "`n== POST kurier (otwarcie skrytek) ==" -ForegroundColor Cyan
$delBody = @{
    order_id = $OrderId
    packages = @(@{
        package_id = $PackageId
        dimensions = @{ height_mm = 150; width_mm = 150; depth_mm = 150 }
    })
}
$rC = Invoke-Api POST "$Team4Base/v1/c/apaches/$ApacheId" $courierToken $delBody
Write-Host "HTTP $($rC.StatusCode): $($rC.Raw)"

Write-Host "`n== PATCH kurier (dostawa -> PARCEL_READY) ==" -ForegroundColor Cyan
$rP = Invoke-Api PATCH "$Team4Base/v1/c/apaches/$ApacheId" $courierToken @{ order_id = $OrderId }
Write-Host "HTTP $($rP.StatusCode): $($rP.Raw)"

Start-Sleep -Seconds 2

Write-Host "`n== GET team6 history (mikola187) ==" -ForegroundColor Cyan
$hist = Invoke-Api GET "$Team6Base/orders/$OrderId/history" $userToken
Write-Host "HTTP $($hist.StatusCode)"
$hist.Raw | Write-Host

$ready = $false
if ($hist.Body -is [array]) {
    $ready = @($hist.Body) | Where-Object { $_.type -eq "PARCEL_READY" -or $_.event_type -eq "PARCEL_READY" }
}
if ($ready) { Write-Host "`nWYNIK: PARCEL_READY OK" -ForegroundColor Green }
else { Write-Host "`nWYNIK: brak PARCEL_READY w historii" -ForegroundColor Red; exit 1 }
