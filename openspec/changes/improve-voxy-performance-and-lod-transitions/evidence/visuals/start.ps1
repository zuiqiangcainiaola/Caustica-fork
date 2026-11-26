param([Parameter(Mandatory)][string]$Label,[Parameter(Mandatory)][string]$Run)
$ErrorActionPreference='Stop'
$instance=(Resolve-Path "D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/$Label").Path
if(Test-Path "$instance/$Run.log"){throw "Run name already exists: $Run"}
Copy-Item -LiteralPath 'D:/biancheng/game/Caustica-test-outputs/2026-11-26/bd81/build/voxy-visuals/visualflight.jar' -Destination "$instance/mods/visualflight.jar"
$env:TEMP=$instance
$env:TMP=$instance
$p=Start-Process 'C:/Program Files/Java/jdk-25.0.2/bin/java.exe' -ArgumentList '@launch.args' -WorkingDirectory $instance -WindowStyle Hidden -RedirectStandardOutput "$instance/$Run.log" -RedirectStandardError "$instance/$Run-err.log" -PassThru
$p.Id
