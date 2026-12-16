# Chay server nghiep vu (127.0.0.1:8080, MySQL the_sac_xe_dien).
# Can bien moi truong THESAC_DB_PASSWORD (xem specs/002-vi-phien-sac/quickstart.md muc 0).
Set-Location $PSScriptRoot
if (-not $env:THESAC_DB_PASSWORD) {
    Write-Host "Chua co bien moi truong THESAC_DB_PASSWORD. Chay database\tao-database.sql, setx roi mo terminal moi." -ForegroundColor Red
    exit 1
}
& mvn -q spring-boot:run
