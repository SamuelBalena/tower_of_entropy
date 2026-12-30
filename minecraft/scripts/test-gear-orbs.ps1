$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $root 'build\headless-tests\gear-orbs'
New-Item -ItemType Directory -Force -Path $out | Out-Null
& javac -encoding UTF-8 -d $out `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\GearRules.java') `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\GearOrbsRules.java') `
    (Join-Path $root 'scripts\tests\GearOrbsTest.java')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java -cp $out GearOrbsTest
exit $LASTEXITCODE
