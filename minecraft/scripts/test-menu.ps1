$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$jdk=Split-Path (Split-Path (Get-Command javac.exe).Source -Parent) -Parent
$out=Join-Path $root '.logs/menu-unit'
New-Item -ItemType Directory -Path $out -Force | Out-Null
& "$jdk/bin/javac.exe" -d $out (Join-Path $root 'src/main/java/com/towerofentropy/client/ui/menu/MenuVideoRules.java') (Join-Path $root 'src/main/java/com/towerofentropy/client/ui/menu/MenuLayoutRules.java') (Join-Path $root 'src/main/java/com/towerofentropy/client/ui/menu/TowerLoadingRules.java') (Join-Path $root 'src/main/java/com/towerofentropy/client/ui/menu/MenuAudioRules.java') (Join-Path $root 'scripts/tests/MenuRulesTest.java')
if($LASTEXITCODE -ne 0){exit $LASTEXITCODE}
& "$jdk/bin/java.exe" -cp $out MenuRulesTest $root
exit $LASTEXITCODE
