param(
    [Parameter(Mandatory)][string]$RunRoot,
    [ValidateSet('normal','legacy','vanilla','w001','w003','w004','w005','showcase')][string]$Mode = 'w005',
    [long]$Seed = 42,
    [switch]$Long,
    [switch]$NoShader,
    [string]$Scenes
)
$ErrorActionPreference = 'Stop'
if (Test-Path -LiteralPath $RunRoot) { throw "Use a new QA directory: $RunRoot" }
$pack = 'Tower of Entropy - Fantasy Foundation.zip'
New-Item -ItemType Directory -Path "$RunRoot/config","$RunRoot/shaderpacks" -Force | Out-Null
$shader = "shaderpacks/$pack"
Copy-Item -LiteralPath $shader -Destination "$RunRoot/shaderpacks/$pack"
$options = Get-Content -LiteralPath 'run/options.txt'
$options = $options -replace '^fullscreen:.*$', 'fullscreen:false'
[IO.File]::WriteAllLines((Join-Path (Resolve-Path -LiteralPath $RunRoot).Path 'options.txt'), [string[]]$options)
@("shaderPack=$pack","enableShaders=$((!$NoShader.IsPresent).ToString().ToLowerInvariant())") |
    Set-Content "$RunRoot/config/oculus.properties" -Encoding ascii
$gpuTool = Get-Command nvidia-smi.exe -ErrorAction SilentlyContinue
$gpu = if ($gpuTool) {
    Start-Process -FilePath $gpuTool.Source -WindowStyle Hidden -PassThru -ArgumentList @(
        '--query-gpu=timestamp,utilization.gpu,memory.used','--format=csv,noheader,nounits','-l','1'
    ) -RedirectStandardOutput "$RunRoot-gpu.csv"
}
try {
    $gradleArgs = @('--offline', '--console=plain', '-I', 'validation/s001/forge.init.gradle',
        '-I', 'validation/biomes-reforged/forge.init.gradle', 'runClient', "-PtoeS001Bench=$RunRoot",
        '-PtoeS001SkipBenchmark', '-PtoeS001Loader', "-PtoeBiomeMode=$Mode", "-PtoeBiomeSeed=$Seed",
        "-PtoeBiomeLong=$($Long.IsPresent)", "-PtoeBiomeScenes=$Scenes")
    $ErrorActionPreference = 'Continue'
    & .\scripts\gradle.ps1 @gradleArgs *> "$RunRoot.log"
    $result = $LASTEXITCODE
} finally {
    $ErrorActionPreference = 'Stop'
    if ($gpu -and !$gpu.HasExited) { Stop-Process -InputObject $gpu }
}
if ($result -or !(Select-String -LiteralPath "$RunRoot.log" -Pattern "TOE_BIOME PASS $Mode" -Quiet)) {
    throw "W005 QA failed. See $RunRoot.log"
}
Select-String -LiteralPath "$RunRoot.log" -Pattern 'TOE_BIOME' | ForEach-Object { $_.Line }
