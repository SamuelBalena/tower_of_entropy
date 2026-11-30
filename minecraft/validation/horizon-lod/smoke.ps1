param(
    [string]$Artifact,
    [Parameter(Mandatory)][string]$Reference,
    [string]$RunRoot = '.logs/horizon-lod/smoke',
    [ValidateSet('Forge','Embeddium','Oculus','Baseline','Fantasy','FantasyBaseline','FullR3')][string[]]$Stage = @('Forge','Embeddium','Oculus'),
    [ValidateSet(32,64,128)][int]$Radius = 32,
    [ValidateRange(120,600)][int]$CaptureTicks = 220,
    [ValidateSet('W001','W001.1')][string]$WorldPreset = 'W001.1',
    [switch]$GenerateLod,
    [switch]$GpuTelemetry,
    [switch]$Panorama,
    [switch]$Reopen,
    [string]$R3Save
)
$ErrorActionPreference = 'Stop'
if ($Stage | Where-Object { $_ -notin @('Baseline','FantasyBaseline') }) {
    if (!$Artifact) { throw 'Horizon stages need -Artifact with the pinned Distant Horizons jar.' }
    $Artifact = (Resolve-Path -LiteralPath $Artifact).Path
}
$Reference = (Resolve-Path -LiteralPath $Reference).Path
$generator = if ($GenerateLod) { 'SURFACE_ONLY' } else { 'DISABLED' }
$saveId = if ($WorldPreset -eq 'W001') { 'replay-expansion-42' } else { 'refined-42' }
$worldArgs = if ($WorldPreset -eq 'W001') { @('-PtoeWorldTrial=6') } else { @('-PtoeWorldTrial=7','-PtoeWorldRefined=true') }
foreach ($mode in $Stage) {
    $instance = Join-Path $RunRoot $mode
    $fullR3 = $mode -eq 'FullR3'
    $shaderEnabled = $fullR3 -or $mode -in @('Fantasy','FantasyBaseline')
    $horizonEnabled = $mode -notin @('Baseline','FantasyBaseline')
    if ($fullR3) {
        if ($Reopen -or !$R3Save -or !(Test-Path -LiteralPath (Join-Path $R3Save 'level.dat'))) {
            throw 'FullR3 needs a completed W001.1 save in -R3Save. The launcher copies it into a new instance.'
        }
    }
    if ($Reopen) {
        if (!(Test-Path -LiteralPath (Join-Path $instance "saves/$saveId/level.dat"))) {
            throw "No completed $saveId save at $instance"
        }
    } else {
        if (Test-Path -LiteralPath $instance) { throw "Use a new isolated QA directory: $instance" }
        $config = Join-Path $instance 'config'
        New-Item -ItemType Directory -Path $config -Force | Out-Null
        Copy-Item -LiteralPath (Join-Path $Reference 'options.txt'),(Join-Path $Reference 'viewpoints-42.csv') -Destination $instance
        $oculusConfig = Join-Path $config 'oculus.properties'
        if ($shaderEnabled) {
            $baseShader = 'Tower of Entropy - Fantasy Foundation.zip'
            $packs = Join-Path $instance 'shaderpacks'
            New-Item -ItemType Directory -Path $packs | Out-Null
            Copy-Item -LiteralPath (Join-Path 'shaderpacks' $baseShader) -Destination $packs
            $shader = $baseShader
            if ($horizonEnabled) {
                $shader = 'Fantasy Foundation - Horizon QA'
                $overlay = Join-Path $packs $shader
                Expand-Archive -LiteralPath (Join-Path $packs $baseShader) -DestinationPath $overlay
                Copy-Item -Path 'validation/horizon-lod/shaders/*' -Destination (Join-Path $overlay 'shaders') -Recurse -Force
            }
            @("shaderPack=$shader", 'enableShaders=true') | Set-Content -LiteralPath $oculusConfig -Encoding ascii
        } else {
            'enableShaders=false' | Set-Content -LiteralPath $oculusConfig -Encoding ascii
        }
        @"
[client]
quickEnableRendering = true
threadPresetSetting = "MINIMAL_IMPACT"

[client.advanced.graphics]
overrideVanillaGraphicsSettings = false

[client.advanced.graphics.quality]
lodChunkRenderDistanceRadius = $Radius

[client.advanced.graphics.experimental]
ignoredDimensionCsv = "minecraft:the_nether,minecraft:the_end"

[client.advanced.graphics.genericRendering]
enableCloudRendering = false

[client.advanced.autoUpdater]
enableAutoUpdater = false

[common.worldGenerator]
generatorPlan = "$generator"
"@ | Set-Content -LiteralPath (Join-Path $config 'DistantHorizons.toml') -Encoding ascii
        if ($fullR3) {
            $saves = Join-Path $instance 'saves'
            $optionsPath = Join-Path $instance 'options.txt'
            $options = Get-Content -LiteralPath $optionsPath -Raw
            $options = $options -replace '(?m)^overrideWidth:\d+', 'overrideWidth:1280' `
                -replace '(?m)^overrideHeight:\d+', 'overrideHeight:720'
            [IO.File]::WriteAllText((Resolve-Path -LiteralPath $optionsPath).Path, $options)
            New-Item -ItemType Directory -Path $saves,(Join-Path $instance 'player_models'),(
                Join-Path $RunRoot '.logs'),(Join-Path $RunRoot 'animation_pipeline/reports') -Force | Out-Null
            Copy-Item -LiteralPath $R3Save -Destination (Join-Path $saves 'TOE_R3') -Recurse
            Get-ChildItem -LiteralPath 'run-r3/player_models' -Filter '*.cpmmodel' |
                Copy-Item -Destination (Join-Path $instance 'player_models')
        }
    }

    $gradleArgs = @('--offline','--daemon','-I','validation/s001/forge.init.gradle','runClient',"-PtoeS001Bench=$instance")
    if ($fullR3) {
        $gradleArgs += @('-PtoeR3','-PtoeS001SkipBenchmark')
    } else {
        $gradleArgs += @('-I','validation/world-expansion/forge.init.gradle','-PtoeS001Standalone',
            "-PtoeWorldCaptureTicks=$CaptureTicks") + $worldArgs
    }
    if (!$fullR3) {
        if ($GenerateLod -or $Reopen -or !$horizonEnabled -or $shaderEnabled) {
            $gradleArgs += '-PtoeWorldSkipTerrainAudit=true'
        }
        if ($Panorama) { $gradleArgs += '-PtoeWorldHorizonPanorama=true' }
    }
    if ($horizonEnabled) {
        $gradleArgs += @('-I','validation/horizon-lod/forge.init.gradle',"-PtoeHorizonArtifact=$Artifact")
    }
    if ($mode -in @('Embeddium','Baseline')) { $gradleArgs += '-PtoeS001Embeddium' }
    if ($mode -eq 'Oculus' -or $shaderEnabled) { $gradleArgs += '-PtoeS001Loader' }
    $resultPrefix = $instance
    if ($Reopen) {
        $gradleArgs += '-PtoeWorldReopen=true'
        $resultPrefix = "$instance-reopened"
    }
    $log = "$resultPrefix.log"
    $sampler = $null
    if ($GpuTelemetry) {
        $gpuTool = Get-Command nvidia-smi.exe -ErrorAction Stop
        $sampler = Start-Process -FilePath $gpuTool.Source -WindowStyle Hidden -PassThru `
            -ArgumentList '--query-gpu=timestamp,utilization.gpu,memory.used,memory.total','--format=csv','--loop=1' `
            -RedirectStandardOutput "$resultPrefix-gpu.csv"
    }
    try {
        $ErrorActionPreference = 'Continue'
        & .\scripts\gradle.ps1 @gradleArgs *> $log
        $status = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = 'Stop'
        if ($sampler -and !$sampler.HasExited) { Stop-Process -InputObject $sampler }
    }
    $completion = if ($fullR3) { 'TOE_R3 DONE' } else { 'TOE_WORLD_TRAVERSE' }
    if ($status -ne 0 -or !(Select-String -LiteralPath $log -Pattern $completion -Quiet)) {
        throw "Horizon stage $mode failed. Check $log."
    }
    if ($shaderEnabled -and (Select-String -LiteralPath $log -Pattern 'Failed to compile|No DH shader found in this pack|Shader compilation failed' -Quiet)) {
        throw "Horizon stage $mode did not load the requested shader. Check $log."
    }
    Get-ChildItem -LiteralPath (Join-Path $instance 'saves') -Recurse -Filter 'DistantHorizons.sqlite' |
        Select-Object FullName,Length | Export-Csv -LiteralPath "$resultPrefix-cache.csv" -NoTypeInformation
}
