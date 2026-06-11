# Tworzy zamowienia w roznych stanach (kurier + klient).
# Uzycie: .\scripts\seed\gen_orders.ps1
# Zwraca manifest z kodami odbioru.

. "$PSScriptRoot\_lib.ps1"

$manifest = @{
    generated_at = (Get-Date).ToString("o")
    api_base     = $SeedBaseUrl
    orders       = @()
}

$scenarios = @(
    @{
        apache_id  = "PCMSMJ"
        order_id   = "IN-READY-01"
        package_id = "PKG-IN-01"
        type       = "incoming_delivered"
        note       = "Paczka czeka na odbior klienta"
    },
    @{
        apache_id  = "PCMSMJ"
        order_id   = "IN-COURIER-01"
        package_id = "PKG-IN-02"
        type       = "incoming_in_transit"
        note       = "Kurier zarezerwowal skrytke, jeszcze nie potwierdzil dostawy"
    },
    @{
        apache_id  = "PCMSMJ"
        order_id   = "IN-FORCE-01"
        package_id = "PKG-IN-03"
        type       = "incoming_delivered"
        note       = "Do testu awaryjnego otwarcia skrytek"
    },
    @{
        apache_id  = "DEMO02"
        order_id   = "IN-READY-02"
        package_id = "PKG-IN-04"
        type       = "incoming_delivered"
        note       = "Drugi automat z zajeta skrytka"
    },
    @{
        apache_id  = "PCMSMJ"
        order_id   = "OUT-SEND-01"
        package_id = "PKG-OUT-01"
        type       = "outgoing_reserved"
        note       = "Klient zarezerwowal skrytke do nadania"
    }
)

Write-Host "=== Generowanie zamowien ($($scenarios.Count)) ===" -ForegroundColor Cyan

foreach ($scenario in $scenarios) {
    $entry = @{
        apache_id  = $scenario.apache_id
        order_id   = $scenario.order_id
        package_id = $scenario.package_id
        type       = $scenario.type
        note       = $scenario.note
        secret_code = $null
    }

    switch ($scenario.type) {
        "incoming_in_transit" {
            Request-CourierDelivery -ApacheId $scenario.apache_id -OrderId $scenario.order_id -PackageId $scenario.package_id | Out-Null
        }
        "incoming_delivered" {
            Request-CourierDelivery -ApacheId $scenario.apache_id -OrderId $scenario.order_id -PackageId $scenario.package_id | Out-Null
            Confirm-CourierDelivery -ApacheId $scenario.apache_id -OrderId $scenario.order_id | Out-Null
            try {
                $entry.secret_code = Get-OrderSecretCode -ApacheId $scenario.apache_id -OrderId $scenario.order_id
            }
            catch {
                Write-Host "[warn] Nie udalo sie pobrac kodu dla $($scenario.order_id): $_" -ForegroundColor Yellow
            }
        }
        "outgoing_reserved" {
            New-OutgoingReservation -ApacheId $scenario.apache_id -OrderId $scenario.order_id -PackageId $scenario.package_id | Out-Null
            try {
                $entry.secret_code = Get-OrderSecretCode -ApacheId $scenario.apache_id -OrderId $scenario.order_id
            }
            catch {
                Write-Host "[warn] Nie udalo sie pobrac kodu dla $($scenario.order_id): $_" -ForegroundColor Yellow
            }
        }
    }

    $manifest.orders += $entry
}

Write-Host "Gotowe." -ForegroundColor Cyan
return $manifest
