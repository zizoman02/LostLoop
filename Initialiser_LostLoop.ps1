[CmdletBinding()] param()
$ErrorActionPreference='Stop'
$root=$PSScriptRoot
$envPath=Join-Path $root '.env'
$lines=@()
$existing=@{}
if (Test-Path -LiteralPath $envPath) {
    $lines=@([System.IO.File]::ReadAllLines($envPath))
    foreach($line in $lines){if($line -match '^([A-Z_][A-Z0-9_]*)='){$existing[$Matches[1]]=$true}}
}
$added=0
foreach($line in [System.IO.File]::ReadAllLines((Join-Path $root '.env.example'))) {
    if($line -match '^([A-Z_][A-Z0-9_]*)=(.*)$') {
        $key=$Matches[1];$value=$Matches[2]
        if(!$existing.ContainsKey($key)) {
            if($value.StartsWith('CHANGE_ME_')) {
                $bytes=New-Object byte[] 24
                $rng=[System.Security.Cryptography.RandomNumberGenerator]::Create()
                try{$rng.GetBytes($bytes)}finally{$rng.Dispose()}
                $value=[Convert]::ToBase64String($bytes).Replace('+','-').Replace('/','_').TrimEnd('=')
            }
            $lines+=($key+'='+$value);$added++
        }
    }
}
if($added -gt 0){
    [System.IO.File]::WriteAllLines($envPath,$lines,(New-Object System.Text.UTF8Encoding($false)))
}
Write-Host 'Configuration privee preparee. Les secrets existants sont conserves.'
Write-Host 'Arretez les anciens TPs utilisant les ports 8761, 8888, 8080 ou 9000.'
Write-Host 'Lancement : docker compose up --build -d --wait'
Write-Host 'Interface : http://localhost:8088 ; Grafana : http://localhost:3000'
