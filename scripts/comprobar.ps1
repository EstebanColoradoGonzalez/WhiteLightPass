#Requires -Version 7.4
<#
.SYNOPSIS
Ejecuta los scripts de comprobación de una o varias aplicaciones y muestra solo una línea por cada uno, y lo que falle.
.DESCRIPTION
Uso, desde la raíz del repositorio:
  pwsh scripts/comprobar.ps1                       verificar.ps1 de las tres aplicaciones
  pwsh scripts/comprobar.ps1 web                   solo la web; para varias, "windows,web"
  pwsh scripts/comprobar.ps1 windows,web -Recorrer además, recorrer.ps1 de cada una que quede en verde
Con -Recorrer no uses el teclado ni el ratón mientras corre.
Van de uno en uno, porque cada script ya reparte su trabajo y dos a la vez se estorbarían. Cada uno tiene su límite de tiempo.
Termina con código 0 solo si todo pasó. Cada script guarda su registro en scripts/registros/.
#>
param([string] $Aplicaciones = 'windows,android,web', [switch] $Recorrer)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8

$known = 'windows', 'android', 'web'
$wanted = @($Aplicaciones -split '[,\s]+' | Where-Object { $_ })
$unknown = @($wanted | Where-Object { $_ -notin $known })
if ($unknown -or -not $wanted) {
    Write-Host "No existe: $($unknown -join ', '). Las aplicaciones son: $($known -join ', ')."
    exit 2
}

# Answers if it is green. The lines of what passed stay in the log of each script.
function Invoke-Script([string] $Application, [string] $Script) {
    $lines = @(& pwsh -NoProfile -File "$PSScriptRoot/$Application/$Script.ps1" 2>&1 | ForEach-Object { "$_" })
    $code = $LASTEXITCODE
    $summary = @($lines | Where-Object { $_ -like 'RESULTADO:*' }) | Select-Object -Last 1
    $isGreen = $code -eq 0 -and $summary -like 'RESULTADO: EN VERDE*'
    Write-Host ('{0,-8} {1,-10} {2}' -f $Application, $Script, ($summary ? $summary.Substring(11) : "EN ROJO. Terminó con código $code y sin resumen"))
    if (-not $isGreen) {
        $lines | Where-Object { $_ -notmatch '^(OK\s|RESULTADO:)' } | Select-Object -First 40 | ForEach-Object { Write-Host "  $_" }
    }
    return $isGreen
}

$isAllGreen = $true
foreach ($application in $known | Where-Object { $_ -in $wanted }) {
    $isGreen = Invoke-Script $application 'verificar'
    if ($isGreen -and $Recorrer) { $isGreen = Invoke-Script $application 'recorrer' }
    elseif ($Recorrer) { Write-Host ('{0,-8} {1,-10} SIN PROBAR: primero tiene que pasar verificar' -f $application, 'recorrer') }
    $isAllGreen = $isAllGreen -and $isGreen
}
exit ($isAllGreen ? 0 : 1)
