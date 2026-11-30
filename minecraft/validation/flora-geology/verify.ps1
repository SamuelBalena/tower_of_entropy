param(
    [Parameter(Mandatory)][string]$RunRoot,
    [ValidateSet('baseline','candidate','gallery','gallery-still')][string]$Mode = 'candidate',
    [string]$Shader = 'shaderpacks/Tower of Entropy - Fantasy Foundation.zip'
)
$ErrorActionPreference = 'Stop'
if (Test-Path -LiteralPath $RunRoot) { throw "Use a new QA directory: $RunRoot" }
$pack = 'Tower of Entropy - Fantasy Foundation.zip'
New-Item -ItemType Directory -Path "$RunRoot/config","$RunRoot/shaderpacks" -Force | Out-Null
$target = "$RunRoot/shaderpacks/$pack"
Copy-Item -LiteralPath $Shader -Destination $target
if ($Mode -eq 'gallery-still') {
    Add-Type -AssemblyName System.IO.Compression
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $archive = [IO.Compression.ZipFile]::Open((Resolve-Path -LiteralPath $target).Path, [IO.Compression.ZipArchiveMode]::Update)
    try {
        $entry = $archive.GetEntry('shaders/lib/vegetation.glsl')
        $reader = [IO.StreamReader]::new($entry.Open())
        try { $source = $reader.ReadToEnd() } finally { $reader.Dispose() }
        $modified = $source.Replace('    vec3 world = player + cameraPosition;',
            "    if (id >= 11208.0 && id <= 11212.0) return vec3(0.0);`n    vec3 world = player + cameraPosition;")
        if ($modified -eq $source) { throw 'W004 wind comparison patch did not match.' }
        $entry.Delete()
        $writer = [IO.StreamWriter]::new($archive.CreateEntry('shaders/lib/vegetation.glsl').Open())
        try { $writer.Write($modified) } finally { $writer.Dispose() }
    } finally { $archive.Dispose() }
}
$options = Get-Content -LiteralPath 'run/options.txt'
$options = $options -replace '^fullscreen:.*$', 'fullscreen:false'
[IO.File]::WriteAllLines((Join-Path (Resolve-Path -LiteralPath $RunRoot).Path 'options.txt'), [string[]]$options)
@("shaderPack=$pack",'enableShaders=true') | Set-Content "$RunRoot/config/oculus.properties" -Encoding ascii
$gpuTool = Get-Command nvidia-smi.exe -ErrorAction SilentlyContinue
$gpu = if ($gpuTool) {
    Start-Process -FilePath $gpuTool.Source -WindowStyle Hidden -PassThru -ArgumentList @(
        '--query-gpu=timestamp,utilization.gpu,memory.used','--format=csv,noheader,nounits','-l','1'
    ) -RedirectStandardOutput "$RunRoot-gpu.csv"
}
try {
    $gradleArgs = @('--offline', '--console=plain', '-I', 'validation/s001/forge.init.gradle',
        '-I', 'validation/flora-geology/forge.init.gradle', 'runClient', "-PtoeS001Bench=$RunRoot",
        '-PtoeS001SkipBenchmark', '-PtoeS001Loader', "-PtoeFloraMode=$Mode")
    $ErrorActionPreference = 'Continue'
    & .\scripts\gradle.ps1 @gradleArgs *> "$RunRoot.log"
    $result = $LASTEXITCODE
} finally {
    $ErrorActionPreference = 'Stop'
    if ($gpu -and !$gpu.HasExited) { Stop-Process -InputObject $gpu }
}
if ($result -or !(Select-String -LiteralPath "$RunRoot.log" -Pattern "TOE_FLORA PASS $Mode" -Quiet)) {
    throw "W004 QA failed. See $RunRoot.log"
}
Select-String -LiteralPath "$RunRoot.log" -Pattern 'TOE_FLORA' | ForEach-Object { $_.Line }
