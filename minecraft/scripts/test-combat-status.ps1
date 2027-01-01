$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $root 'build\headless-tests\combat-status'
New-Item -ItemType Directory -Force -Path $out | Out-Null
javac -encoding UTF-8 -d $out `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\ArpgScale.java') `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\GearRules.java') `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\CombatStatusRules.java') `
    (Join-Path $PSScriptRoot 'tests\CombatStatusRulesTest.java')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp $out CombatStatusRulesTest $root
exit $LASTEXITCODE
