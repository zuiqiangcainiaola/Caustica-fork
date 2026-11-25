param([Parameter(Mandatory)][string]$Instance, [Parameter(Mandatory)][string]$Out)
$ErrorActionPreference = 'Stop'
$instancePath = (Resolve-Path -LiteralPath $Instance).Path
$launch = [IO.File]::ReadAllLines((Join-Path $instancePath 'launch.args'))
$cp = ($launch | Where-Object { $_.Contains(';') } | Select-Object -First 1).Trim('"')
$cp += ';' + (Join-Path $instancePath 'mods/caustica-0.5.jar')
$outDir = (New-Item -ItemType Directory -Force $Out).FullName
$classes = (New-Item -ItemType Directory -Force (Join-Path $outDir 'classes')).FullName
$jdk = 'C:/Program Files/Java/jdk-25.0.2/bin'
& "$jdk/javac.exe" --release 25 -proc:none -cp $cp -d $classes "$PSScriptRoot/MaskedTiles.java" "$PSScriptRoot/TerrainHook.java"
if ($LASTEXITCODE) { exit $LASTEXITCODE }
Copy-Item -LiteralPath "$PSScriptRoot/fabric.mod.json","$PSScriptRoot/maskedtiles.mixins.json" -Destination $classes
& "$jdk/jar.exe" --create --file "$outDir/maskedtiles.jar" -C $classes .
exit $LASTEXITCODE
