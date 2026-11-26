param(
    [ValidateSet('priority','terrain','terrain-after-priority','light')][string]$Batch='priority',
    [ValidateSet('native','rr')][string]$Mode='native',
    [ValidatePattern('^[0-9a-f]{7,40}$')][string]$Candidate='2412657',
    [ValidatePattern('^[0-9A-Fa-f]{64}$')][string]$CandidateSha256,
    [string]$CandidateJar,
    [switch]$OnlyCandidate,
    [string]$Take,
    [switch]$PrepareOnly
)
$ErrorActionPreference='Stop'
$archive='D:/biancheng/game/Caustica-fork/build'
$root='D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b'
$queues=(Resolve-Path 'D:/biancheng/game/Caustica-test-outputs/2026-11-26/bd81/build/voxy-visuals/a1-wallclock-queues').Path
$digests=@{
    '2412657'='917EA5CDD8F5F4308034973B9FF6EC9298540F8E6B29140C508A9353667B63B0'
    '96eb28e'='6645D0D652BC9111AD01C6791CC329EFB3D2FC7B89AADEBFDBE1693AB7398A4C'
    '19a8166'='0D94129D92532DF74075080BB7F9D5D23C0225896EF19FCB998595243F8C43E5'
    '877ff8b'='150A18F64FA115B43D1473C21691EF56E7D199432ACBC35CA9936B7B24743514'
    '60d5d78'='9C08F0EB74829E46743A499CD681C270CF85EB4129FA1B880CDC3E52CC197BFF'
}
if(!$CandidateSha256){$CandidateSha256=$digests[$Candidate]}
if(!$CandidateSha256){throw "Supply the integrated JAR SHA-256 for $Candidate"}
$versions=@()
if(!$OnlyCandidate){
    $versions+=@{id='d97a729'; jar="$archive/voxy-phase4/phase3-caustica-0.5.jar"; sha='866E0B4DC0DBE3D62E4182BE9E4568779D8514CCDE4DFD69428DE189B618EBBA'}
}
if(!$CandidateJar){$CandidateJar="$archive/voxy-integration/caustica-$Candidate.jar"}
$versions+=@{id=$Candidate; jar=$CandidateJar; sha=$CandidateSha256}
$snapshot='4C486BA996B2B891394F1C9B6F99DD162270ED2A860770BCE01486EC272B76BD'
if((Get-FileHash -LiteralPath "$archive/voxy-integration/OSHACRA-performance-a1.zip").Hash -ne $snapshot){throw 'Formal snapshot digest changed'}
$profiles=if($Batch -eq 'light'){@('light','off')}else{@('terrain')}
$sessions=@()
foreach($version in $versions){
    if((Get-FileHash -LiteralPath $version.jar).Hash -ne $version.sha){throw "JAR digest changed for $($version.id)"}
    foreach($profile in $profiles){
        $label="a1-$($version.id)-$profile-$Mode"
        $instance="$root/$label"
        if(!(Test-Path -LiteralPath $instance)){
            $configArgs=if($profile -eq 'terrain'){@('--view','8','--radius','128')}else{@('--view','3','--radius','48')}
            if($profile -eq 'off'){$configArgs += '--without-voxy'}
            python -B "$PSScriptRoot/prepare.py" $label $Mode --root $root --jar $version.jar @configArgs
            if($LASTEXITCODE){exit $LASTEXITCODE}
        }
        if((Get-FileHash -LiteralPath "$instance/mods/caustica-0.5.jar").Hash -ne $version.sha){throw "Installed JAR differs: $instance"}
        $sessions+="$profile=$instance"
        Write-Output "$($version.id) $profile $Mode $instance"
    }
}
if($PrepareOnly){return}
$range=switch($Batch){
    'priority' {@('--first','tower-inner-anchor','--last','tower-traverse')}
    'terrain-after-priority' {@('--first','bridge')}
    default {@()}
}
if($Take){$range=@($range)+@('--take',$Take)}
python -B "$PSScriptRoot/suite.py" run $queues @sessions @range
exit $LASTEXITCODE
