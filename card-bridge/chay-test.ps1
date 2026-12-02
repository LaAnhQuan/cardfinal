# Bien dich applet + card-bridge + test, roi chay test (the jCardSim).
# Cach chay:  cd E:\Document\JAVA_CARD\Card_Final\card-bridge ; .\chay-test.ps1
$ErrorActionPreference = 'Continue'
$goc = $PSScriptRoot
$lib = Join-Path $goc '..\applet-test\lib'
$out = Join-Path $goc 'out-test'
$jar = (Get-ChildItem $lib -Filter *.jar | ForEach-Object { $_.FullName }) -join ';'

if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force $out | Out-Null

$nguon = @(Get-ChildItem -Recurse -Filter *.java (Join-Path $goc '..\applet\src')) +
         @(Get-ChildItem -Recurse -Filter *.java (Join-Path $goc 'src')) +
         @(Get-ChildItem -Recurse -Filter *.java (Join-Path $goc 'test'))
& javac -nowarn -encoding UTF-8 --release 17 -cp $jar -d $out ($nguon | ForEach-Object { $_.FullName })
if ($LASTEXITCODE -ne 0) { Write-Host 'LOI BIEN DICH' -ForegroundColor Red; exit 1 }

& java -jar (Join-Path $lib 'junit-platform-console-standalone-1.11.4.jar') execute `
    --class-path "$out;$jar" --scan-class-path $out --disable-banner --details=tree
exit $LASTEXITCODE
