param([string]$OutputDir='D:/biancheng/game/Caustica-test-outputs/2026-11-26/bd81/build/voxy-visuals')
$ErrorActionPreference='Stop'
$base='D:/biancheng/game/Caustica-fork/build/voxy-phase4/coast-p3'
$out=(New-Item -Type Directory -Force (Join-Path $OutputDir 'probe-classes')).FullName
$env:TEMP=(New-Item -Type Directory -Force (Join-Path (Split-Path $out) 'tmp')).FullName
$env:TMP=$env:TEMP
$cp=([IO.File]::ReadAllLines("$base/launch.args") | Where-Object { $_.Contains(';') } | Select-Object -First 1).Trim('"')
$cp+=';'+((Get-ChildItem "$base/.fabric" -Recurse -Filter '*.jar').FullName -join ';')
$jdk='C:/Program Files/Java/jdk-25.0.2/bin'
& "$jdk/javac.exe" -proc:none -cp $cp -d $out (Get-ChildItem "$PSScriptRoot/driver/*.java").FullName
if($LASTEXITCODE){exit $LASTEXITCODE}
& "$jdk/jar.exe" cf (Join-Path $OutputDir 'visualflight.jar') -C $out visual -C "$PSScriptRoot/driver" fabric.mod.json -C "$PSScriptRoot/driver" visual.mixins.json
exit $LASTEXITCODE
