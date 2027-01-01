$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $root 'build\headless-tests\inventory-conservation'
New-Item -ItemType Directory -Force -Path $out | Out-Null
javac -encoding UTF-8 -d $out `
    (Join-Path $root 'src\main\java\com\towerofentropy\rpg\AttributeRequirements.java') `
    (Join-Path $PSScriptRoot 'tests\InventoryConservationTest.java')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp $out InventoryConservationTest $root
exit $LASTEXITCODE
