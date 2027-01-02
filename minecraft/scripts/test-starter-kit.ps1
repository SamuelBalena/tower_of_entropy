$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$out = Join-Path $root 'build\headless-tests\starter-kit'
New-Item -ItemType Directory -Force -Path $out | Out-Null
javac -encoding UTF-8 -d $out (Join-Path $PSScriptRoot 'tests\StarterKitTest.java')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp $out StarterKitTest $root
exit $LASTEXITCODE
