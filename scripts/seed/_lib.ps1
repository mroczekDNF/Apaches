# Shared helpers for demo data seeding via REST API (curl.exe).

$script:SeedRepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$script:SeedBaseUrl = if ($env:APACHES_API_URL) { $env:APACHES_API_URL.TrimEnd("/") } else { "http://localhost:8080" }
$script:SeedCurlTimeout = 60

function Get-SeedToken {
    if ($env:APACHES_TOKEN) {
        return $env:APACHES_TOKEN.Trim()
    }

    $tokenFile = Join-Path $SeedRepoRoot ".bruno-all.token"
    if (Test-Path $tokenFile) {
        return (Get-Content $tokenFile -Raw).Trim()
    }

    throw "Brak tokenu. Uruchom: scripts/e2e-fetch-token.ps1"
}

function Invoke-SeedApi {
    param(
        [Parameter(Mandatory)][string]$Method,
        [Parameter(Mandatory)][string]$Path,
        $Body = $null,
        [switch]$SkipOnConflict
    )

    $uri = "$SeedBaseUrl$Path"
    $token = Get-SeedToken
    $tmpBody = $null

    $args = @(
        "-s", "-S",
        "--max-time", $SeedCurlTimeout,
        "-w", "`n__HTTP__%{http_code}",
        "-X", $Method,
        "-H", "Authorization: Bearer $token",
        "-H", "Accept: application/json"
    )

    if ($null -ne $Body) {
        $tmpBody = Join-Path $env:TEMP "seed-body-$([Guid]::NewGuid().ToString('N')).json"
        ($Body | ConvertTo-Json -Depth 10 -Compress) | Set-Content -Path $tmpBody -Encoding UTF8 -NoNewline
        $args += @("-H", "Content-Type: application/json", "--data-binary", "@$tmpBody")
    }

    $args += $uri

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
        throw "API $Method $Path - brak odpowiedzi HTTP: $raw"
    }

    if ($SkipOnConflict -and $status -eq 409) {
        return @{ StatusCode = 409; Body = $null; Raw = $content }
    }

    if ($status -lt 200 -or $status -ge 300) {
        throw "API $Method $Path failed ($status): $content"
    }

    $parsed = $null
    if ($content) {
        $parsed = $content | ConvertFrom-Json
    }

    return @{
        StatusCode = $status
        Body       = $parsed
        Raw        = $content
    }
}

function New-DemoLockerGrid {
    param(
        [int]$Count = 24,
        [int]$BaseMm = 450
    )

    1..$Count | ForEach-Object {
        $idx = $_
        $accessibility = "NONE"
        if ($idx % 6 -eq 0) { $accessibility = "BOTTOM" }
        elseif ($idx % 8 -eq 0) { $accessibility = "TOP" }

        @{
            index         = $idx
            dimensions    = @{
                height_mm = $BaseMm
                width_mm  = $BaseMm - 80
                depth_mm  = $BaseMm + 40
            }
            accessibility = $accessibility
        }
    }
}

function New-SmallPackage {
    param([string]$PackageId)
    @{
        package_id = $PackageId
        dimensions = @{
            height_mm = 150
            width_mm  = 150
            depth_mm  = 150
        }
    }
}

function Register-ApacheIfMissing {
    param([hashtable]$Apache)

    $result = Invoke-SeedApi -Method POST -Path "/v1/apaches" -Body $Apache -SkipOnConflict
    if ($result.StatusCode -eq 201) {
        Write-Host "[apache] Utworzono $($Apache.apache_id)" -ForegroundColor Green
        return $true
    }

    Write-Host "[apache] Pomijam $($Apache.apache_id) (juz istnieje)" -ForegroundColor Yellow
    return $false
}

function New-IncomingReservation {
    param(
        [string]$ApacheId,
        [string]$OrderId,
        [string]$PackageId
    )

    $body = @{
        order_id = $OrderId
        packages = @(New-SmallPackage -PackageId $PackageId)
    }

    $result = Invoke-SeedApi -Method POST -Path "/v1/u/apaches/$ApacheId/incoming-reservations" -Body $body -SkipOnConflict
    if ($result.StatusCode -eq 409) {
        Write-Host "[order] Pomijam rezerwacje $OrderId (juz istnieje)" -ForegroundColor Yellow
        return $null
    }

    Write-Host "[order] Rezerwacja INCOMING: $OrderId na $ApacheId" -ForegroundColor Green
    return $result.Body
}

function Request-CourierDelivery {
    param(
        [string]$ApacheId,
        [string]$OrderId,
        [string]$PackageId
    )

    New-IncomingReservation -ApacheId $ApacheId -OrderId $OrderId -PackageId $PackageId | Out-Null

    $body = @{
        order_id = $OrderId
        packages = @(New-SmallPackage -PackageId $PackageId)
    }

    $result = Invoke-SeedApi -Method POST -Path "/v1/c/apaches/$ApacheId" -Body $body
    Write-Host "[order] Kurier otworzyl skrytki: $OrderId na $ApacheId" -ForegroundColor Green
    return $result.Body
}

function Confirm-CourierDelivery {
    param(
        [string]$ApacheId,
        [string]$OrderId
    )

    $body = @{ order_id = $OrderId }
    $result = Invoke-SeedApi -Method PATCH -Path "/v1/c/apaches/$ApacheId" -Body $body
    Write-Host "[order] Dostawa potwierdzona: $OrderId" -ForegroundColor Green
    return $result.Body
}

function New-OutgoingReservation {
    param(
        [string]$ApacheId,
        [string]$OrderId,
        [string]$PackageId
    )

    $body = @{
        order_id = $OrderId
        packages = @(New-SmallPackage -PackageId $PackageId)
    }

    $result = Invoke-SeedApi -Method POST -Path "/v1/u/apaches/$ApacheId/outgoing-reservations" -Body $body -SkipOnConflict
    if ($result.StatusCode -eq 409) {
        Write-Host "[order] Pomijam $OrderId (juz istnieje)" -ForegroundColor Yellow
        return $null
    }

    Write-Host "[order] Rezerwacja nadania: $OrderId na $ApacheId" -ForegroundColor Green
    return $result.Body
}

function Get-OrderSecretCode {
    param(
        [string]$ApacheId,
        [string]$OrderId
    )

    $body = @{ order_id = $OrderId }
    $result = Invoke-SeedApi -Method POST -Path "/v1/u/apaches/$ApacheId/codes" -Body $body
    return $result.Body.code.code
}

function Submit-ApacheReport {
    param(
        [string]$ApacheId,
        [string]$Description
    )

    $body = @{ description = $Description }
    Invoke-SeedApi -Method POST -Path "/v1/c/apaches/$ApacheId/reports" -Body $body | Out-Null
    Write-Host "[report] Zgloszenie na $ApacheId" -ForegroundColor Green
}
