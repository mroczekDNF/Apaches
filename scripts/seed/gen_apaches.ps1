# Tworzy automaty paczkowe (rola: apache manager).
# Uzycie: .\scripts\seed\gen_apaches.ps1

. "$PSScriptRoot\_lib.ps1"

$demoApaches = @(
    @{
        apache_id           = "PCMSMJ"
        location            = "15 Ulica Florianska, Krakow"
        accessibility       = "NONE"
        working_hours_model = "ROUND_THE_CLOCK"
        working_hours       = @()
        lockers             = @(New-DemoLockerGrid -Count 24)
    },
    @{
        apache_id           = "DEMO02"
        location            = "42 Ulica Marszalkowska, Warsaw"
        accessibility       = "BOTTOM"
        working_hours_model = "HOURS"
        working_hours       = @(
            @{ day_of_week = 1; open_time = "08:00:00"; close_time = "20:00:00" },
            @{ day_of_week = 2; open_time = "08:00:00"; close_time = "20:00:00" },
            @{ day_of_week = 3; open_time = "08:00:00"; close_time = "20:00:00" },
            @{ day_of_week = 4; open_time = "08:00:00"; close_time = "20:00:00" },
            @{ day_of_week = 5; open_time = "08:00:00"; close_time = "20:00:00" },
            @{ day_of_week = 6; open_time = "10:00:00"; close_time = "16:00:00" }
        )
        lockers             = @(New-DemoLockerGrid -Count 12 -BaseMm 400)
    },
    @{
        apache_id           = "DEMO03"
        location            = "7 Rynek Glowny, Gdansk"
        accessibility       = "TOP"
        working_hours_model = "ROUND_THE_CLOCK"
        working_hours       = @()
        lockers             = @(New-DemoLockerGrid -Count 8 -BaseMm 380)
    }
)

Write-Host "=== Generowanie automatow ($($demoApaches.Count)) ===" -ForegroundColor Cyan
Write-Host "API: $SeedBaseUrl"

foreach ($apache in $demoApaches) {
    Register-ApacheIfMissing -Apache $apache | Out-Null
}

Write-Host "Gotowe." -ForegroundColor Cyan
