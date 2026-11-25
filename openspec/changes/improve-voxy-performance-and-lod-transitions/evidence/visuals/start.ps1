param([Parameter(Mandatory)][string]$Label,[Parameter(Mandatory)][string]$Run)
$ErrorActionPreference='Stop'
$instance=(Resolve-Path "build/voxy-visuals/$Label").Path
if(Test-Path "$instance/$Run.log"){throw "Run name already exists: $Run"}
Copy-Item -LiteralPath 'build/voxy-visuals/visualflight.jar' -Destination "$instance/mods/visualflight.jar"
$p=Start-Process 'C:/Program Files/Java/jdk-25.0.2/bin/java.exe' -ArgumentList '@launch.args' -WorkingDirectory $instance -WindowStyle Hidden -RedirectStandardOutput "$instance/$Run.log" -RedirectStandardError "$instance/$Run-err.log" -PassThru
$p.Id
