$ErrorActionPreference = "Stop"
$root = Resolve-Path (Join-Path $PSScriptRoot "..")
$out = Join-Path $root "build\headless-defense"
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Path $out | Out-Null
$sources = @(
    (Join-Path $root "src\main\java\com\towerofentropy\rpg\CombatDefenseRules.java"),
    (Join-Path $root "src\main\java\com\towerofentropy\rpg\ArpgScale.java"),
    (Join-Path $root "src\main\java\com\towerofentropy\rpg\GearRules.java"),
    (Join-Path $root "src\main\java\com\towerofentropy\rpg\GearOrbsRules.java"),
    (Join-Path $root "scripts\tests\CombatDefenseRulesTest.java")
)
& javac -d $out $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java -cp $out CombatDefenseRulesTest
exit $LASTEXITCODE
