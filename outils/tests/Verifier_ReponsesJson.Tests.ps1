$ErrorActionPreference='Stop'
$verifier=Join-Path (Split-Path $PSScriptRoot -Parent) 'Verifier_LostLoop.ps1'
$tokens=$null
$parseErrors=$null
$tree=[System.Management.Automation.Language.Parser]::ParseFile($verifier,[ref]$tokens,[ref]$parseErrors)
if($parseErrors.Count -ne 0){throw 'Le script de verification ne peut pas etre analyse.'}
$callDefinition=$tree.Find({param($node)
    $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq 'Call'
},$true)
if($null -eq $callDefinition){throw 'Fonction Call introuvable.'}

function Test-JsonResponses([switch]$LegacyJsonArrays){
    # Execute the production response reader with an HTTP double, without .env.
    . ([scriptblock]::Create($callDefinition.Extent.Text))
    function Invoke-WebRequest {
        param($Method,$Uri,$Headers,$UseBasicParsing,$ContentType,$Body)
        [pscustomobject]@{Content=$script:testJson}
    }
    if($LegacyJsonArrays -and $PSVersionTable.PSVersion.Major -ge 7){
        # Reproduce Windows PowerShell 5.1's single-output JSON array behavior.
        function ConvertFrom-Json {
            [CmdletBinding()]
            param([Parameter(ValueFromPipeline=$true)][string]$InputObject)
            process {
                Microsoft.PowerShell.Utility\ConvertFrom-Json -InputObject $InputObject -NoEnumerate
            }
        }
    }
    $cases=@(
        @{Json='[]';Count=0},
        @{Json='[{"id":1}]';Count=1},
        @{Json='[{"id":1},{"id":2}]';Count=2},
        @{Json='{"id":1,"status":"CLOTURE"}';Count=1},
        @{Json='null';Count=0},
        @{Json='';Count=0}
    )
    foreach($case in $cases){
        $script:testJson=$case.Json
        $actual=@(Call 'Get' '/test' 'test-token-not-a-credential')
        if($actual.Count -ne $case.Count){
            throw ('Comptage JSON incorrect : {0}, attendu={1}, observe={2}, legacy={3}' -f $case.Json,$case.Count,$actual.Count,$LegacyJsonArrays)
        }
        foreach($item in $actual){
            if($item -is [array]){throw 'Un tableau JSON est reste imbrique dans la sortie.'}
            if($null -eq $item.id){throw 'La reponse JSON a perdu son identifiant.'}
        }
    }
}

Test-JsonResponses
Test-JsonResponses -LegacyJsonArrays
Write-Host 'Reponses JSON verifiees : listes vides, un/deux elements et objet, modes natif et compatible 5.1.'
