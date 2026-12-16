# Chay toan bo test server tren database the_sac_xe_dien_test (Flyway xoa sach roi dung lai bang).
Set-Location $PSScriptRoot
if (-not $env:THESAC_DB_PASSWORD) {
    Write-Host "Chua co bien moi truong THESAC_DB_PASSWORD." -ForegroundColor Red
    Write-Host "Can chay database\tao-database.sql (tao database test + tai khoan thesac_app), setx roi mo terminal moi." -ForegroundColor Red
    exit 1
}
& mvn test
exit $LASTEXITCODE
