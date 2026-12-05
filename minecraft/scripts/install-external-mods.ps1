[CmdletBinding()]
param([ValidateRange(1,5)][int]$Stage=5,[switch]$Elytra,[switch]$ExtraPerformance)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$cache=Join-Path $root '.downloads/toe-integrations'
New-Item -ItemType Directory -Force $cache | Out-Null
$lock=Get-Content -Raw -LiteralPath (Join-Path $root 'gradle/external-mods.lock.json') | ConvertFrom-Json
$entries=@($lock | Select-Object -First ($Stage+1))
$entries+=(Get-Content -Raw -LiteralPath (Join-Path $root 'gradle/infiniverse.lock.json') | ConvertFrom-Json)
$entries+=(Get-Content -Raw -LiteralPath (Join-Path $root 'gradle/presence-footsteps.lock.json') | ConvertFrom-Json)
$entries+=@((Get-Content -Raw -LiteralPath (Join-Path $root 'gradle/belt-mods.lock.json') | ConvertFrom-Json) | Where-Object slug -eq curios)
if($ExtraPerformance) {
    $entries+=@(Get-Content -Raw -LiteralPath (Join-Path $root 'gradle/extra-performance.lock.json') | ConvertFrom-Json)
}
foreach($entry in $entries) {
    $target=Join-Path $cache $entry.file
    if((Test-Path -LiteralPath $target) -and (Get-FileHash -LiteralPath $target -Algorithm SHA512).Hash -eq $entry.sha512) { continue }
    $partial="$target.partial"
    Invoke-WebRequest -UseBasicParsing $entry.url -OutFile $partial
    if((Get-FileHash -LiteralPath $partial -Algorithm SHA512).Hash -ne $entry.sha512) { throw "SHA-512 mismatch for $($entry.file)." }
    Move-Item -Force -LiteralPath $partial -Destination $target
}
if($Elytra -or $Stage -eq 5) {
    $filename='elytra_ender_dragon-1.0.1-mc1.20.1.zip'
    $url="https://cdn.modrinth.com/data/8g0CaQ2G/versions/SlqwHa8t/$filename"
    $sha='9bdf8575cb77904530e871942cbf9c236c7a536a5b240b7ee17860e3f96eaa3421ded9a276cb91e1af3a91b6ee7ef414b869bdc49bc1d84c3b2350120e9d0ce1'
    $target=Join-Path $cache $filename
    if((Test-Path -LiteralPath $target) -and (Get-FileHash -LiteralPath $target -Algorithm SHA512).Hash -eq $sha) { return }
    $partial=Join-Path $cache "$filename.partial"
    Invoke-WebRequest -UseBasicParsing $url -OutFile $partial
    if((Get-FileHash -LiteralPath $partial -Algorithm SHA512).Hash -ne $sha) { throw 'Elytra pack SHA-512 mismatch.' }
    Move-Item -Force -LiteralPath $partial -Destination $target
}
