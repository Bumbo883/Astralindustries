[CmdletBinding()]
param(
    [string]$ProjectPath = (Join-Path $PSScriptRoot '..\Astral-Industries-0.9.0-alpha.25'),
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$resolvedProject = (Resolve-Path -LiteralPath $ProjectPath -ErrorAction Stop).Path
$wrapper = Join-Path $resolvedProject 'gradlew.bat'

if (-not (Test-Path -LiteralPath $wrapper -PathType Leaf) -or
    -not (Test-Path -LiteralPath (Join-Path $resolvedProject 'build.gradle') -PathType Leaf)) {
    throw "ProjectPath precisa apontar para uma pasta de versão com gradlew.bat e build.gradle: $resolvedProject"
}

$common = @('--console=plain')
if ($Offline) { $common += '--offline' }

Push-Location -LiteralPath $resolvedProject
try {
    Write-Host '==> Compilando o mod e gerando o JAR'
    & $wrapper build @common
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    Write-Host '==> Executando GameTests industriais isolados'
    $testArgs = @('runGameTestServer', '-PindustrialTests', '--project-cache-dir', '.gradle/industrial-tests') + $common
    & $wrapper @testArgs
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    Write-Host 'Validação concluída: build e GameTests aprovados.'
}
finally {
    Pop-Location
}
