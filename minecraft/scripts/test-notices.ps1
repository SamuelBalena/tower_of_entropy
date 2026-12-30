$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$jdk=Split-Path (Split-Path (Get-Command javac.exe).Source -Parent) -Parent
$out=Join-Path $root '.logs/notices-unit'
New-Item -ItemType Directory -Path $out -Force | Out-Null
& "$jdk/bin/javac.exe" -d $out (Join-Path $root 'scripts/tests/TopNoticesRulesTest.java')
if($LASTEXITCODE -ne 0){exit $LASTEXITCODE}
& "$jdk/bin/java.exe" -cp $out TopNoticesRulesTest
exit $LASTEXITCODE
