param(
    [Parameter(Mandatory)][string]$RuntimeJar,
    [Parameter(Mandatory)][string]$LibrariesDirectory,
    [string]$OutputDirectory = (Join-Path $PSScriptRoot 'build')
)
$ErrorActionPreference = 'Stop'
$runtime = (Resolve-Path -LiteralPath $RuntimeJar).Path
$libraries = (Resolve-Path -LiteralPath $LibrariesDirectory).Path
$javac = (Get-Command javac.exe -ErrorAction Stop).Source
$jar = (Get-Command jar.exe -ErrorAction Stop).Source
$classpath = (@($runtime) + @(Get-ChildItem -LiteralPath $libraries -Recurse -File -Filter '*.jar' | ForEach-Object FullName)) -join ';'
$classpath = $classpath.Replace('\', '/')
$output = [IO.Path]::GetFullPath($OutputDirectory)
New-Item -ItemType Directory -Path $output -Force | Out-Null
foreach ($variant in @(
    @{Directory='full';Source='Rules5Probe.java';Main='local.rules5.Rules5Probe';Name='CarpetRules5Probe'},
    @{Directory='base';Source='BaseRules5Probe.java';Main='local.rules5.BaseRules5Probe';Name='CarpetRules5BaseProbe'}
)) {
    $classes = Join-Path $output ($variant.Directory + '/classes')
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    $argumentsFile = Join-Path $output ($variant.Directory + '/javac.args')
    $argumentsText = @('-proc:none','-encoding','UTF-8','-classpath',('"'+$classpath+'"'),'-d',('"'+$classes.Replace('\','/')+'"'),('"'+(Join-Path $PSScriptRoot $variant.Source).Replace('\','/')+'"')) -join "`n"
    [IO.File]::WriteAllText($argumentsFile,$argumentsText,[Text.UTF8Encoding]::new($false))
    & $javac ('@' + $argumentsFile)
    if ($LASTEXITCODE -ne 0) { throw "Probe compilation failed: $($variant.Name)" }
    $descriptor = "name: $($variant.Name)`nversion: '1.0'`nmain: $($variant.Main)`napi-version: '1.21'`nfolia-supported: true`n"
    [IO.File]::WriteAllText((Join-Path $classes 'plugin.yml'),$descriptor,[Text.UTF8Encoding]::new($false))
    $artifact = Join-Path $output ($variant.Name + '.jar')
    & $jar --create --file $artifact -C $classes .
    if ($LASTEXITCODE -ne 0) { throw "Probe archive failed: $($variant.Name)" }
    Write-Output "Built $artifact"
}
