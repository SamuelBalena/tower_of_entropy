$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $root 'build\headless-tests\passive-tree'
New-Item -ItemType Directory -Force -Path $out | Out-Null
javac -encoding UTF-8 -d $out `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\ArpgScale.java') `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\GearRules.java') `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\PassiveTreeRules.java') `
    (Join-Path $PSScriptRoot 'tests\PassiveTreeTest.java')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp $out PassiveTreeTest $root
exit $LASTEXITCODE
