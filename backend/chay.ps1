# Chay card-bridge (Spring Boot).
#   .\chay.ps1                 -> the gia lap jCardSim, 1 dau doc o cong 8090
#   .\chay.ps1 -DauDoc 3       -> 3 dau doc: 8090 (quay), 8091 (tram 1), 8092 (tram 2), dung chung kho the
#   .\chay.ps1 -Cong 9000      -> doi cong dau tien
#   .\chay.ps1 -The pcsc       -> JCIDE (bat simulator truoc) hoac dau doc that qua PC/SC (chi 1 dau doc)
# Web chon dau doc bang tham so ?bridge=8091 tren dia chi trang (xem web\src\app\may.ts).
param(
    [ValidateSet('sim', 'pcsc')][string]$The = 'sim',
    [ValidateRange(1024, 65535)][int]$Cong = 8090,
    [ValidateRange(1, 10)][int]$DauDoc = 1
)
Set-Location $PSScriptRoot
& mvn -q spring-boot:run "-Dspring-boot.run.arguments=--the.che-do=$The --server.port=$Cong --the.so-dau-doc=$DauDoc"
