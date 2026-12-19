# Read an extracted full distribution. This script never starts a server.
[CmdletBinding()]
param(
    [Parameter(Mandatory)] [string] $RuntimeDirectory,
    [string] $TransformedClasses
)

$ErrorActionPreference = 'Stop'
$runtime = (Resolve-Path -LiteralPath $RuntimeDirectory).Path
$server = Join-Path $runtime 'versions/26.3/lophine-26.3.jar'
$libraries = Join-Path $runtime 'libraries'
if (!(Test-Path -LiteralPath $server -PathType Leaf)) { throw 'Expected an extracted full 26.3 server' }
$archives = @(Get-ChildItem -LiteralPath $libraries -Filter '*.jar' -File -Recurse | Sort-Object FullName)
if ($archives.Count -eq 0) { throw 'No extracted libraries' }

# Use JDK argument files to keep long Windows class paths out of the command line.
$scratch = [IO.Path]::Combine([IO.Path]::GetTempPath(), 'carpet-check-' + [guid]::NewGuid().ToString('N'))
[IO.Directory]::CreateDirectory($scratch) | Out-Null
try {
    $classPath = (@($scratch, $server) + $archives.FullName) -join [IO.Path]::PathSeparator
    $arguments = Join-Path $scratch 'classpath.args'
    [IO.File]::WriteAllText($arguments, '-classpath "' + $classPath.Replace('\', '/') + '"', [Text.UTF8Encoding]::new($false))
    $argumentFile = '@' + $arguments
    & javac -encoding UTF-8 -proc:none $argumentFile -d $scratch (Join-Path $PSScriptRoot 'ProfileProbe.java') (Join-Path $PSScriptRoot 'ConfigPublicationProbe.java')
    if ($LASTEXITCODE -ne 0) { throw 'Failed to compile the timing checks' }
    & java $argumentFile fun.bm.lophine.carpet.ProfileProbe
    if ($LASTEXITCODE -ne 0) { throw 'Timing or gate check failed' }
    # Keep any files created during logging bootstrap in the throwaway folder.
    Push-Location -LiteralPath $scratch
    try {
        & java '-Dterminal.jline=false' '-Djava.util.concurrent.ForkJoinPool.common.parallelism=4' $argumentFile ConfigPublicationProbe
        if ($LASTEXITCODE -ne 0) { throw 'Configuration publication check failed' }
    } finally {
        Pop-Location
    }
    if ($TransformedClasses) {
        & java (Join-Path $PSScriptRoot 'Transformed.java') (Resolve-Path -LiteralPath $TransformedClasses).Path
        if ($LASTEXITCODE -ne 0) { throw 'Transformed class check failed' }
    }
} finally {
    # Delete only the individual files produced by this probe and its now empty directories.
    $leaf = Join-Path $scratch 'fun/bm/lophine/carpet'
    foreach ($file in @('classpath.args', 'ConfigPublicationProbe.class', 'logs/latest.log', 'fun/bm/lophine/carpet/ProfileProbe.class')) {
        $path = Join-Path $scratch $file
        if (Test-Path -LiteralPath $path -PathType Leaf) { Remove-Item -LiteralPath $path -Force }
    }
    foreach ($path in @((Join-Path $scratch 'logs'), $leaf, (Join-Path $scratch 'fun/bm/lophine'), (Join-Path $scratch 'fun/bm'), (Join-Path $scratch 'fun'), $scratch)) {
        if ([IO.Directory]::Exists($path)) { [IO.Directory]::Delete($path, $false) }
    }
}
