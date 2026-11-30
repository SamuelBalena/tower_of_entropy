param(
    [Parameter(Mandatory)][string]$RunRoot,
    [string]$Shader = 'shaderpacks/Tower of Entropy - Fantasy Foundation.zip',
    [long]$Seed = 42,
    [switch]$Natural,
    [switch]$Control,
    [string]$WorldCopy,
    [switch]$GalleryBenchmark,
    [switch]$GroundedR3,
    [switch]$Cosmic,
    [string]$LeafTextureReference
)
$ErrorActionPreference = 'Stop'
if (Test-Path -LiteralPath $RunRoot) { throw "Use a new QA directory: $RunRoot" }
$pack = 'Tower of Entropy - Fantasy Foundation.zip'
New-Item -ItemType Directory -Path "$RunRoot/config","$RunRoot/shaderpacks" -Force | Out-Null
Copy-Item -LiteralPath $Shader -Destination "$RunRoot/shaderpacks/$pack"
$options = Get-Content -LiteralPath 'run/options.txt'
$options = $options -replace '^fullscreen:.*$', 'fullscreen:false'
if ($GalleryBenchmark -and (!$WorldCopy -or $Natural)) { throw 'Gallery benchmark requires a flat gallery copy.' }
if ($LeafTextureReference) {
    $packPath = Join-Path $RunRoot 'resourcepacks/previous-leaf-textures'
    $textures = Join-Path $packPath 'assets/towerofentropy/textures/block'
    New-Item -ItemType Directory -Path $textures -Force | Out-Null
    Get-ChildItem -LiteralPath $LeafTextureReference -Filter '*_leaves.png' | Copy-Item -Destination $textures
    '{"pack":{"pack_format":15,"description":"Previous W003 foliage for QA"}}' |
        Set-Content -LiteralPath (Join-Path $packPath 'pack.mcmeta') -Encoding ascii
    $options = @($options | Where-Object { $_ -notlike 'resourcePacks:*' }) +
        'resourcePacks:["vanilla","mod_resources","file/previous-leaf-textures"]'
}
[IO.File]::WriteAllLines((Join-Path (Resolve-Path -LiteralPath $RunRoot).Path 'options.txt'), [string[]]$options)
if ($WorldCopy) {
    New-Item -ItemType Directory -Path "$RunRoot/saves" | Out-Null
    Copy-Item -LiteralPath $WorldCopy -Destination "$RunRoot/saves/tree-sky-qa" -Recurse
}
@("shaderPack=$pack",'enableShaders=true') | Set-Content "$RunRoot/config/oculus.properties" -Encoding ascii
$gradleArgs = @('--offline','--console=plain','-I','validation/s001/forge.init.gradle',
    '-I','validation/tree-sky/forge.init.gradle','runClient',"-PtoeS001Bench=$RunRoot",
    '-PtoeS001SkipBenchmark','-PtoeS001Loader',"-PtoeTreeNatural=$($Natural.IsPresent)",
    "-PtoeTreeControl=$($Control.IsPresent)","-PtoeTreeReopen=$([bool]$WorldCopy)",
    "-PtoeTreeGalleryBench=$($GalleryBenchmark.IsPresent)","-PtoeTreeSeed=$Seed",
    "-PtoeTreeGroundedR3=$($GroundedR3.IsPresent)", "-PtoeTreeCosmic=$($Cosmic.IsPresent)")
$gpuTool = Get-Command nvidia-smi.exe -ErrorAction SilentlyContinue
$gpu = if ($gpuTool) {
    Start-Process -FilePath $gpuTool.Source -WindowStyle Hidden -PassThru -ArgumentList @(
        '--query-gpu=timestamp,utilization.gpu,memory.used','--format=csv,noheader,nounits','-l','1'
    ) -RedirectStandardOutput "$RunRoot-gpu.csv"
}
try {
    $ErrorActionPreference = 'Continue'
    & .\scripts\gradle.ps1 @gradleArgs *> "$RunRoot.log"
    $result = $LASTEXITCODE
} finally {
    $ErrorActionPreference = 'Stop'
    if ($gpu -and !$gpu.HasExited) { Stop-Process -InputObject $gpu }
}
if ($result -or !(Select-String -LiteralPath "$RunRoot.log" -Pattern 'TOE_TREE_SKY PASS' -Quiet)) {
    throw "Tree/sky QA failed. See $RunRoot.log"
}
