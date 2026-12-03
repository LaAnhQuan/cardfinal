# Chay backend Spring Boot (cong 8090).
#   .\chay.ps1              -> the gia lap jCardSim
#   .\chay.ps1 -The pcsc    -> JCIDE (bat simulator truoc) hoac dau doc that qua PC/SC
param([ValidateSet('sim', 'pcsc')][string]$The = 'sim')
Set-Location $PSScriptRoot
& mvn -q spring-boot:run "-Dspring-boot.run.arguments=--the.che-do=$The"
