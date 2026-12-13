[CmdletBinding()]
param(
    [string]$ProjectPath = (Join-Path $PSScriptRoot '..\Astral-Industries-0.9.0-alpha.25')
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath $ProjectPath -ErrorAction Stop).Path
$data = Join-Path $root 'src/main/resources/data/astral_industries'
$destinations = @('moon', 'mars', 'europa', 'titan', 'triton', 'proxima_b')
$regions = @{
    moon = 'moon_ice_fields'
    mars = 'mars_hematite_fields'
    europa = 'europa_salt_fields'
    titan = 'titan_compound_fields'
    triton = 'triton_crystal_fields'
    proxima_b = 'proxima_crystal_fields'
}

foreach ($id in $destinations) {
    $dimension = Get-Content -LiteralPath (Join-Path $data "dimension/$id.json") -Raw | ConvertFrom-Json
    $biomeName = "astral_industries:$id"
    if ($dimension.generator.type -ne 'minecraft:noise' -or
        $dimension.generator.settings -ne $biomeName) {
        throw "Unexpected dimension/biome mapping for $id (review migration before changing this baseline)."
    }
    $noise = Get-Content -LiteralPath (Join-Path $data "worldgen/noise_settings/$id.json") -Raw | ConvertFrom-Json
    $biomeIds = @($id)
    if ($regions.ContainsKey($id)) {
        $region = $regions[$id]
        $source = $dimension.generator.biome_source
        $sourceIds = @($source.biomes | ForEach-Object { $_.biome })
        if ($source.type -ne 'minecraft:multi_noise' -or
            ($sourceIds -join ',') -ne "$biomeName,astral_industries:$region" -or
            $noise.noise_router.temperature.noise -ne 'minecraft:temperature') {
            throw "$id must preserve its legacy biome and include $region."
        }
        $biomeIds += $region
    }
    else {
        if ($dimension.generator.biome_source.type -ne 'minecraft:fixed' -or
            $dimension.generator.biome_source.biome -ne $biomeName) {
            throw "Unexpected legacy biome source for $id."
        }
    }
    foreach ($biomeId in $biomeIds) {
        $biome = Get-Content -LiteralPath (Join-Path $data "worldgen/biome/$biomeId.json") -Raw | ConvertFrom-Json
        foreach ($featureId in @($biome.features | ForEach-Object { $_ } | Where-Object { $_ })) {
            if ($featureId -notmatch '^astral_industries:([a-z0-9_]+)$') { continue }
            $name = $Matches[1]
            $placed = Get-Content -LiteralPath (Join-Path $data "worldgen/placed_feature/$name.json") -Raw | ConvertFrom-Json
            if ($placed.feature -notmatch '^astral_industries:([a-z0-9_]+)$') {
                throw "Unknown configured feature for $featureId."
            }
            $null = Get-Content -LiteralPath (Join-Path $data "worldgen/configured_feature/$($Matches[1]).json") -Raw | ConvertFrom-Json
        }
    }
    Write-Host "OK $id : dimension, noise settings and placed/configured features"
}
