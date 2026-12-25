# Tao cap khoa RSA-1024 cua server (khoi phuc the khi quen PIN, hop 16/12 muc 8).
# Khoa rieng ghi vao FILE NGOAI REPO; KHONG dua vao git, KHONG gui cho ai.
#   Mac dinh: %USERPROFILE%\.thesac\khoa-server.pem
#   Doi cho:  dat bien moi truong THESAC_KHOA_SERVER truoc (setx THESAC_KHOA_SERVER "D:\...\khoa.pem")
# Khong ghi de file da co: mat khoa cu = moi the da phat hanh khong khoi phuc duoc nua.
Set-Location $PSScriptRoot
$duong = $env:THESAC_KHOA_SERVER
if (-not $duong) { $duong = Join-Path $env:USERPROFILE ".thesac\khoa-server.pem" }
if (Test-Path $duong) {
    Write-Host "Da co khoa server o $duong - giu nguyen (xoa file nay = the cu khong khoi phuc duoc)." -ForegroundColor Yellow
    exit 0
}
& mvn -q compile
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java -cp target/classes thesac.server.bao_mat.TaoKhoaServer "$duong"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "Khoi dong lai server de nap khoa. Sao luu file nay o noi an toan." -ForegroundColor Green
