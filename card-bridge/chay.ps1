# Chay card-bridge.
#   .\chay.ps1              -> the gia lap jCardSim, cong 8090
#   .\chay.ps1 -The pcsc    -> the that / dau doc ao JCIDE qua PC/SC
param([string]$The = 'sim', [int]$Cong = 8090)
$ErrorActionPreference = 'Continue'
$goc = $PSScriptRoot
$lib = Join-Path $goc '..\applet-test\lib'
$out = Join-Path $goc 'out'
$jar = (Get-ChildItem $lib -Filter *.jar | ForEach-Object { $_.FullName }) -join ';'

if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force $out | Out-Null
$nguon = @(Get-ChildItem -Recurse -Filter *.java (Join-Path $goc '..\applet\src')) +
         @(Get-ChildItem -Recurse -Filter *.java (Join-Path $goc 'src'))
& javac -nowarn -encoding UTF-8 --release 17 -cp $jar -d $out ($nguon | ForEach-Object { $_.FullName })
if ($LASTEXITCODE -ne 0) { Write-Host 'LOI BIEN DICH' -ForegroundColor Red; exit 1 }

& java -cp "$out;$jar" cardbridge.Main --the $The --cong $Cong
