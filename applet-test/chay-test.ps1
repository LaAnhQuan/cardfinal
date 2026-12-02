# Bien dich applet + test, roi chay toan bo test tren jCardSim.
# Cach chay:  cd E:\Document\JAVA_CARD\Card_Final\applet-test ; .\chay-test.ps1
$ErrorActionPreference = 'Continue' # javac in ghi chu ra stderr; chi dung khi ma thoat khac 0
$goc = $PSScriptRoot
$out = Join-Path $goc 'out'
$cp  = (Join-Path $goc 'lib\*')

if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force $out | Out-Null

$nguon = @(Get-ChildItem -Recurse -Filter *.java (Join-Path $goc '..\applet\src')) +
         @(Get-ChildItem -Recurse -Filter *.java (Join-Path $goc 'src'))
& javac -nowarn -encoding UTF-8 --release 8 -cp $cp -d $out ($nguon | ForEach-Object { $_.FullName })
if ($LASTEXITCODE -ne 0) { Write-Host 'LOI BIEN DICH' -ForegroundColor Red; exit 1 }

$jar = (Get-ChildItem (Join-Path $goc 'lib') -Filter *.jar | ForEach-Object { $_.FullName }) -join ';'
& java -jar (Join-Path $goc 'lib\junit-platform-console-standalone-1.11.4.jar') execute `
    --class-path "$out;$jar" --scan-class-path $out --disable-banner --details=tree
exit $LASTEXITCODE
