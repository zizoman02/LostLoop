[CmdletBinding()] param()
$ErrorActionPreference='Stop'
$root=$PSScriptRoot
$envPath=Join-Path $root '.env'
if (!(Test-Path -LiteralPath $envPath)) {
    $lines=@()
    foreach($line in [System.IO.File]::ReadAllLines((Join-Path $root '.env.example'))) {
        if($line -match '^([A-Z_]+)=') {
            $key=$Matches[1];$bytes=New-Object byte[] 24
            $rng=[System.Security.Cryptography.RandomNumberGenerator]::Create()
            try{$rng.GetBytes($bytes)}finally{$rng.Dispose()}
            $value=[Convert]::ToBase64String($bytes).Replace('+','-').Replace('/','_').TrimEnd('=')
            $lines+=($key+'='+$value)
        }
    }
    [System.IO.File]::WriteAllLines($envPath,$lines,(New-Object System.Text.UTF8Encoding($false)))
}
Write-Host 'Configuration privee preparee dans .env. Ce fichier est exclu de Git.'
Write-Host 'Arretez les anciens TPs utilisant les ports 8761, 8888, 8080 ou 9000.'
Write-Host 'Lancement : docker compose up --build -d --wait'
