$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$jdk=Split-Path (Split-Path (Get-Command javac.exe).Source -Parent) -Parent
$out=Join-Path $root '.logs/hud-config-unit'
New-Item -ItemType Directory -Path $out -Force | Out-Null
& "$jdk/bin/javac.exe" -d $out (Join-Path $root 'src/main/java/com/towerofentropy/client/ui/HudLayoutConfig.java') (Join-Path $root 'scripts/tests/HudLayoutConfigTest.java')
if($LASTEXITCODE -ne 0){exit $LASTEXITCODE}
& "$jdk/bin/java.exe" -cp $out HudLayoutConfigTest
exit $LASTEXITCODE
