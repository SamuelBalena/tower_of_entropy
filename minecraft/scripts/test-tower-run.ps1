$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $root 'build\headless-tests\tower-run'
New-Item -ItemType Directory -Force -Path $out | Out-Null
& javac -encoding UTF-8 -d $out `
    (Join-Path $root 'src\main\java\com\towerofentropy\dimensions\TowerRunRules.java') `
    (Join-Path $root 'scripts\tests\TowerRunRulesTest.java')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java -cp $out TowerRunRulesTest
exit $LASTEXITCODE
