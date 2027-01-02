[CmdletBinding()] param([string]$BaseUrl='http://localhost:9000')
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$reportPath=Join-Path $root 'verification.local.json'
if(Test-Path $reportPath){Remove-Item -LiteralPath $reportPath}
$values=@{}
foreach($line in [System.IO.File]::ReadAllLines((Join-Path $root '.env'))){if($line -match '^([A-Z_]+)=(.+)$'){$values[$Matches[1]]=$Matches[2]}}
function Token([string]$Client,[string]$Secret){
    $r=Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/realms/lostloop/protocol/openid-connect/token' -Body @{grant_type='client_credentials';client_id=$Client;client_secret=$Secret}
    return $r.access_token
}
$student=Token 'test-etudiant' $values['STUDENT_TEST_SECRET']
$manager=Token 'test-gestionnaire' $values['MANAGER_TEST_SECRET']
function Call([string]$Method,[string]$Path,[string]$Token,[object]$Body=$null,[hashtable]$Extra=@{}){
    $headers=@{Authorization='Bearer '+$Token}
    foreach($key in $Extra.Keys){$headers[$key]=$Extra[$key]}
    $arguments=@{Method=$Method;Uri=$BaseUrl+$Path;Headers=$headers;UseBasicParsing=$true}
    if($null -ne $Body){$arguments.ContentType='application/json';$arguments.Body=$Body|ConvertTo-Json -Depth 10}
    $reply=Invoke-WebRequest @arguments
    if($reply.Content){
        # Windows PowerShell 5.1 emits a JSON array as one pipeline object,
        # including [] which would otherwise be counted as one remaining match.
        $parsed=$reply.Content|ConvertFrom-Json
        foreach($item in $parsed){$item}
    }
}
function Wait-LostLoopReady(
    [string]$Token,
    [int]$TimeoutSeconds=180,
    [int]$StableSeconds=35,
    [int]$PollMilliseconds=2000
){
    # Container health does not prove that Eureka and the client caches have
    # converged. Probe only reads; never retry a business POST or PATCH here.
    $paths=@('/api/declarations','/api/matches?declarationId=0','/api/claims','/api/returns')
    $deadline=[DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
    $readySince=$null
    $lastState='Aucune route verifiee.'
    $announced=$null
    do {
        $pending=@()
        foreach($path in $paths){
            if([DateTime]::UtcNow -ge $deadline){break}
            try {
                $reply=Invoke-WebRequest -UseBasicParsing -Method Get -Uri ($BaseUrl+$path) -Headers @{Authorization='Bearer '+$Token} -TimeoutSec 5
                if([int]$reply.StatusCode -ne 200){
                    throw ('Reponse inattendue sur {0} : HTTP {1}.' -f $path,$reply.StatusCode)
                }
            } catch {
                $response=$_.Exception.Response
                if($null -ne $response){
                    $status=[int]$response.StatusCode
                    if($status -lt 500 -or $status -gt 599){
                        throw ('Verification de disponibilite refusee : {0} retourne HTTP {1}.' -f $path,$status)
                    }
                    $pending+=('{0}=HTTP {1}' -f $path,$status)
                } else {
                    if($_.Exception.Message -like 'Reponse inattendue*'){throw}
                    $pending+=('{0}=connexion indisponible' -f $path)
                }
            }
        }
        if([DateTime]::UtcNow -ge $deadline){break}
        if($pending.Count -eq 0){
            if($null -eq $readySince){$readySince=[DateTime]::UtcNow}
            if(([DateTime]::UtcNow-$readySince).TotalSeconds -ge $StableSeconds){
                Write-Host 'Routes disponibles : decouverte et routage stabilises.'
                return
            }
            $lastState='Les quatre routes repondent ; stabilisation des caches de decouverte.'
        } else {
            $readySince=$null
            $lastState=$pending -join '; '
        }
        if($lastState -ne $announced){
            Write-Host ('Attente de disponibilite : '+$lastState)
            $announced=$lastState
        }
        Start-Sleep -Milliseconds $PollMilliseconds
    }while([DateTime]::UtcNow -lt $deadline)
    throw ('Routes indisponibles ou instables apres {0}s : {1}' -f $TimeoutSeconds,$lastState)
}
try{Invoke-WebRequest -UseBasicParsing -Uri ($BaseUrl+'/api/declarations')|Out-Null;throw 'Un appel anonyme a ete accepte.'}
catch{if($null -eq $_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 401){throw}}

Wait-LostLoopReady $student

$date=(Get-Date).ToString('yyyy-MM-dd')
$lost=Call 'Post' '/api/declarations' $student @{type='PERDU';category='Telephone';description='Telephone noir, donnees fictives';location='Bibliotheque';date=$date}
$found=Call 'Post' '/api/declarations' $student @{type='TROUVE';category='Telephone';description='Telephone trouve, donnees fictives';location='Bibliotheque';date=$date}
$matches=@(Call 'Post' ('/api/matches?lostId='+$lost.id) $student)
if($matches.Count -lt 1){throw 'Aucune correspondance generee.'}
$claim=Call 'Post' '/api/claims' $student @{lostId=$lost.id;foundId=$found.id;proof='Preuve fictive reservee au demandeur et au gestionnaire'}
try{Call 'Patch' ('/api/claims/'+$claim.id+'/decision') $student @{decision='ACCEPTEE';motif='Test interdit'}|Out-Null;throw 'Un etudiant a pu valider une reclamation.'}
catch{if($null -eq $_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 403){throw}}
$null=Call 'Patch' ('/api/claims/'+$claim.id+'/decision') $manager @{decision='ACCEPTEE';motif='Preuve fictive verifiee lors de la demonstration'}
$slot=[Uri]::EscapeDataString((Get-Date).AddDays(1).ToString('s'))
$query='/api/returns?claimId='+$claim.id+'&slot='+$slot+'&pointAccueil=Accueil'
$key=[guid]::NewGuid().ToString()
$a=Call 'Post' $query $manager $null @{'Idempotency-Key'=$key}
$b=Call 'Post' $query $manager $null @{'Idempotency-Key'=$key}
if($a.id -ne $b.id){throw 'Le rejeu de la cle a cree une seconde restitution.'}
$first=Call 'Patch' ('/api/returns/'+$a.id+'/complete') $manager
$second=Call 'Patch' ('/api/returns/'+$a.id+'/complete') $manager
if($first.dateRemise -ne $second.dateRemise){throw 'La confirmation repetee a change la date de remise.'}
$deadline=[DateTime]::UtcNow.AddSeconds(60)
do {
    $declaration=Call 'Get' ('/api/declarations/'+$found.id) $student
    $remaining=@(Call 'Get' ('/api/matches?declarationId='+$lost.id) $student)
    if($declaration.status -eq 'CLOTURE' -and $remaining.Count -eq 0){break}
    if([DateTime]::UtcNow -gt $deadline){
        throw ('Attente de cloture expiree : declaration {0}, statut={1}, correspondances actives={2}. Consulter les logs et les evenements outbox.' -f $found.id,$declaration.status,$remaining.Count)
    }
    Start-Sleep -Seconds 2
}while($true)
$report=[ordered]@{result='PASS';lostId=$lost.id;foundId=$found.id;claimId=$claim.id;returnId=$a.id;anonymousStatus=401;studentDecisionStatus=403;idempotentScheduling=$true;idempotentCompletion=$true;kafkaClosureObserved=$true}
[System.IO.File]::WriteAllText($reportPath,($report|ConvertTo-Json),(New-Object System.Text.UTF8Encoding($false)))
Write-Host 'Parcours LostLoop verifie : REST, Feign, JWT, droits, idempotence et cloture Kafka.' -ForegroundColor Green
Write-Host 'Le resultat reel est dans verification.local.json. Aucun token n''y est enregistre.'
