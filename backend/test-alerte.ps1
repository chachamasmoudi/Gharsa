# Test du moteur d'analyse. Arrêtez le simulateur avant (il enverrait des mesures en parallèle).
# Usage : .\test-alerte.ps1 -PlotId 2 -Email vous@exemple.com -Password "votre_mot_de_passe"
# La parcelle doit appartenir au compte utilisé. Le mot de passe n'est pas enregistré.
param(
    [int]$PlotId = 2,
    [Parameter(Mandatory=$true)][string]$Email,
    [Parameter(Mandatory=$true)][string]$Password
)

$api = "http://localhost:7070/api/v1"
$login = Invoke-RestMethod -Method Post -Uri "$api/auth/login" -ContentType "application/json" `
    -Body (@{ email = $Email; password = $Password } | ConvertTo-Json)
$headers = @{ Authorization = "Bearer $($login.token)" }

function Send-Reading([string]$type, [double]$value, [string]$unit) {
    $c = New-Object System.Net.Sockets.TcpClient("127.0.0.1", 9090)
    $stream = $c.GetStream()
    $w = New-Object System.IO.StreamWriter($stream); $w.AutoFlush = $true
    $r = New-Object System.IO.StreamReader($stream)
    $v = $value.ToString([System.Globalization.CultureInfo]::InvariantCulture)
    $w.WriteLine("{`"plotId`":$PlotId,`"sensorType`":`"$type`",`"value`":$v,`"unit`":`"$unit`"}")
    $resp = $r.ReadLine()
    $c.Close()
    Start-Sleep -Seconds 2   # laisse le temps à JMS et à l'analyse
    return $resp
}

function Show-Open([string]$titre) {
    $open = Invoke-RestMethod -Uri "$api/plots/$PlotId/alerts?status=OPEN" -Headers $headers
    Write-Host "$titre -> alertes ouvertes : $(@($open).Count)"
    $open | ForEach-Object { Write-Host "   [$($_.level)] $($_.message)" }
}

Write-Host "1) Envoi d'une humidité du sol critique (12 %)"
Send-Reading "SOIL_MOISTURE" 12 "%" | Write-Host
Show-Open "Après le 1er envoi (attendu : 1 alerte CRITICAL)"

Write-Host "2) Même valeur une seconde fois"
Send-Reading "SOIL_MOISTURE" 12 "%" | Write-Host
Show-Open "Après le 2e envoi (attendu : toujours 1, pas de doublon)"

Write-Host "3) Envoi d'une valeur normale (55 %)"
Send-Reading "SOIL_MOISTURE" 55 "%" | Write-Host
Show-Open "Après la valeur normale (attendu : 0, alerte fermée)"

Write-Host "4) Analyse et recommandations"
Invoke-RestMethod -Uri "$api/plots/$PlotId/analysis" -Headers $headers | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "$api/plots/$PlotId/recommendations" -Headers $headers | ConvertTo-Json -Depth 5