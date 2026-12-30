$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$jdk=Split-Path (Split-Path (Get-Command javac.exe).Source -Parent) -Parent
$out=Join-Path $root '.logs/char-ui-unit'
New-Item -ItemType Directory -Path $out -Force | Out-Null
& "$jdk/bin/javac.exe" -d $out (Join-Path $root 'src/main/java/com/towerofentropy/rpg/GearRules.java') (Join-Path $root 'src/main/java/com/towerofentropy/rpg/CharacterStatusCalculator.java') (Join-Path $root 'src/main/java/com/towerofentropy/inventory/AccessoryRules.java') (Join-Path $root 'scripts/tests/CharacterUiRulesTest.java')
if($LASTEXITCODE -ne 0){exit $LASTEXITCODE}
& "$jdk/bin/java.exe" -cp $out CharacterUiRulesTest $root
exit $LASTEXITCODE
