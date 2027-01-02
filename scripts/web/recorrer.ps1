#Requires -Version 7.4
<#
.SYNOPSIS
Recorre la web en Chromium, Edge, Firefox y el Chrome anterior, con las pruebas de e2e/ y los casos que necesitan un navegador real.
.DESCRIPTION
Uso, desde la raíz del repositorio:
  pwsh scripts/web/recorrer.ps1                                       todos los casos, en todos los navegadores
  pwsh scripts/web/recorrer.ps1 -Casos "US-001 QA-05,US-001 QA-07"    solo esos, completos
  pwsh scripts/web/recorrer.ps1 -Rapido                               solo crear la bóveda y abrirla, en Chromium
No uses el teclado ni el ratón mientras corre: en QA-06 los navegadores pasan al frente un momento.
Sirve la página en este equipo y usa perfiles de navegador nuevos, que borra al final. Nunca abre tu perfil ni la
página publicada, y solo termina los navegadores que inició.
La primera vez descarga los navegadores de Playwright y el Chrome anterior, que queda en WhiteLightPassWeb/tmp/.
Termina con código 0 solo si todo pasó. El registro queda en scripts/registros/web-recorrer/, con una captura por
cada caso que falle.
#>
[CmdletBinding()]
param([string[]] $Casos, [switch] $Rapido)

. "$PSScriptRoot/../CheckReport.ps1"
. "$PSScriptRoot/../CaseSelection.ps1"
. "$PSScriptRoot/Node24.ps1"

$Current = 'Chromium', 'Edge', 'Firefox'
$Real = 'Chromium real', 'Edge real', 'Firefox real'
$Previous = 'Chrome anterior'
# What each case needs to be tested. One that is missing in a browser is not a success.
$Cases = @(
    @{ Id = 'US-001 QA-01'; What = 'Crear la bóveda'; Browsers = $Current + $Previous }
    @{ Id = 'US-001 QA-05'; What = 'Encontrar la bóveda cerrada al volver'; Browsers = $Current }
    @{ Id = 'US-001 QA-06'; What = 'No bloquear al pasar a otra pestaña o aplicación'; Browsers = $Current + $Real }
    @{ Id = 'US-001 QA-07'; What = 'Abrir sin conexión'; Browsers = $Current + $Previous }
    @{ Id = 'US-001 QA-12'; What = 'Avisar si no hay espacio'; Browsers = 'Chromium', 'Edge' }
    @{ Id = 'US-001 QA-13'; What = 'Usar una sola pestaña'; Browsers = $Current }
    @{ Id = 'US-001 QA-15'; What = 'No abrir ni tocar una copia alterada'; Browsers = $Current }
    @{ Id = 'US-001 QA-16'; What = 'No dejar nada legible'; Browsers = $Current + $Real }
    @{ Id = 'US-001 QA-18'; What = 'No comunicarse con nadie más'; Browsers = $Current }
    @{ Id = 'US-001 QA-19'; What = 'Sobrevivir a un cierre de golpe al crear'; Browsers = $Current + $Real }
    @{ Id = 'US-001 QA-20'; What = 'Abrir las copias de las otras aplicaciones'; Browsers = $Current }
)

Set-CaseSelection $PSBoundParameters
$watch = [Diagnostics.Stopwatch]::StartNew()
Start-Report 'web-recorrer'
$Temp = Join-Path $RepositoryRoot "$WebProject/tmp"
$Profiles = Join-Path $Temp 'perfiles'
$Results = Join-Path $ReportFolder 'resultados.json'

# The version before the one that is published now, as a program of its own that does not touch the installed one.
function Get-PreviousChrome {
    $folder = Join-Path $Temp 'chrome'
    try {
        $site = 'https://googlechromelabs.github.io/chrome-for-testing'
        $stable = (Invoke-RestMethod "$site/last-known-good-versions.json" -TimeoutSec 20).channels.Stable.version
        $milestone = ([version]$stable).Major
        $all = (Invoke-RestMethod "$site/latest-versions-per-milestone-with-downloads.json" -TimeoutSec 20).milestones
        $previous = $all.([string]($milestone - 1))
        $place = Join-Path $folder $previous.version
        if (-not (Test-Path "$place/chrome-win64/chrome.exe")) {
            # Only this script writes here: what is there is from an older version or a download that did not end.
            Remove-Item $folder -Recurse -Force -ErrorAction Ignore
            $null = New-Item -ItemType Directory -Force $folder
            $url = ($previous.downloads.chrome | Where-Object platform -EQ 'win64').url
            Write-Log "Descarga: $url"
            $ProgressPreference = 'SilentlyContinue'
            Invoke-WebRequest $url -OutFile "$folder/chrome.zip" -TimeoutSec 300
            Expand-Archive "$folder/chrome.zip" "$place.parcial"
            Move-Item "$place.parcial" $place
            Remove-Item "$folder/chrome.zip"
        }
    }
    catch { Write-Log "No se pudo consultar o descargar el Chrome anterior: $($_ | Out-String)" }
    # Without connection, the one that was downloaded before is enough.
    return Get-Item "$folder/*/chrome-win64/chrome.exe" -ErrorAction Ignore | Select-Object -First 1
}

function Test-NeedsBrowser([string[]] $Names) {
    return @($Selected | ForEach-Object { $_.Browsers } | Where-Object { $_ -in $Names }).Count -gt 0
}

# Playwright groups the tests by file and by describe.
function Get-Specs($Suite) {
    if ($Suite.PSObject.Properties['specs']) { $Suite.specs }
    if ($Suite.PSObject.Properties['suites']) { $Suite.suites | ForEach-Object { Get-Specs $_ } }
}

function Add-Case([hashtable] $Case, [object[]] $Tests) {
    $own = @($Tests | Where-Object { $_.Title -match "^$($Case.Id)\b" })
    $failed = @($own | Where-Object { $_.Status -notin 'expected', 'skipped' })
    # Strict mode does not let an empty list, or one of empty values, be asked for a property.
    $passed = @($own | Where-Object Status -EQ 'expected' | ForEach-Object Browser)
    $missing = @($Case.Browsers | Where-Object { $_ -notin $passed })
    $name = "$($Case.Id) $($Case.What)"
    if ($failed) {
        $lines = $failed | ForEach-Object { "$($_.Browser): $($_.Title -replace "^$($Case.Id) ")`n             $($_.Error)" }
        Add-Check 'FALLA' $name ("`n           " + ($lines -join "`n           "))
        return
    }
    if ($missing) {
        Add-Check 'SIN PROBAR' $name "falta en $($missing -join ', ')"
        return
    }

    $detail = $Case.Browsers -join ', '
    $ends = @($own | ForEach-Object Vault | Where-Object { $_ })
    if ($ends) {
        $whole = @($ends | Where-Object { $_ -eq 'whole' }).Count
        $detail += "; $($ends.Count) navegadores terminados: $whole con la bóveda completa y $($ends.Count - $whole) sin ella"
    }
    Add-Check 'OK' $name $detail
}

function Invoke-Walk([string] $PreviousChrome) {
    $env:WLP_PREVIOUS_CHROME = $PreviousChrome
    $env:WLP_REAL_BROWSERS = (Test-NeedsBrowser $Real) ? '1' : ''
    $env:WLP_MANUAL_CHECKS = ''
    $env:PLAYWRIGHT_JSON_OUTPUT_FILE = $Results
    $arguments = @('test', '--reporter=list,json', '--output', "../scripts/registros/web-recorrer/capturas")
    if (-not $IsWholeWalk) {
        # Without spaces or with quotes: Start-Process joins the arguments and would split them.
        $arguments += '--grep', (($Selected | ForEach-Object { "$($_.Id -replace ' ', '.')\b" }) -join '|')
        $arguments += $Selected.Browsers | Select-Object -Unique | ForEach-Object { "`"--project=$_`"" }
    }
    $run = Wait-Tool (Start-NodeTool 'playwright' '@playwright/test/cli.js' $arguments 420)
    if (-not $run.IsOnTime) {
        Add-Check 'FALLA' 'Recorrido' 'se detuvo por pasar de su límite'
        return
    }
    if (-not (Test-Path $Results)) {
        Add-ToolCheck 'Recorrido' $run 'Error:|\[ERROR\]|error TS'
        return
    }

    $report = Get-Content $Results -Raw | ConvertFrom-Json -Depth 50
    $tests = @(foreach ($spec in $report.suites | ForEach-Object { Get-Specs $_ }) {
            foreach ($test in $spec.tests) {
                $last = @($test.results)[-1]
                $failure = if ($last -and $last.PSObject.Properties['error']) { $last.error.message } else { '' }
                [pscustomobject]@{
                    Title = $spec.title; Browser = $test.projectName; Status = $test.status
                    Error = ($failure -replace '\x1b\[[0-9;]*m' -split '\r?\n' | Where-Object { $_.Trim() } | Select-Object -First 1)
                    Vault = $test.annotations | Where-Object type -EQ 'vault' | Select-Object -First 1 -ExpandProperty description
                }
            }
        })
    foreach ($case in $Selected) { Add-Case $case $tests }

    # Whatever is not in the table, such as a new test or a problem of the whole run.
    $others = @($tests | Where-Object { $title = $_.Title; -not ($Cases | Where-Object { $title -match "^$($_.Id)\b" }) })
    if ($others) { Add-Check 'FALLA' 'Otros casos' "agrégalos a la tabla de este script: $(@($others | ForEach-Object Title) -join '; ')" }
    if (-not $run.Passed -and 'FALLA' -notin $ReportResults) { Add-Check 'FALLA' 'Playwright' 'terminó con error; mira el registro' }
}

# Ends the browsers that were left alive, which only this walk uses, and deletes their profiles.
function Clear-Profiles {
    if (-not (Test-Path $Profiles)) { return }
    Get-CimInstance Win32_Process | Where-Object {
        $_.Name -match '^(chrome|msedge|firefox)\.exe$' -and "$($_.CommandLine)".Contains($Profiles)
    } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction Ignore }
    for ($try = 1; (Test-Path $Profiles) -and $try -le 20; $try++) {
        Remove-Item $Profiles -Recurse -Force -ErrorAction Ignore
        if (Test-Path $Profiles) { Start-Sleep -Milliseconds 250 }
    }
}

if (-not (Confirm-CaseSelection $Cases.Id)) { exit (Complete-Report $watch.Elapsed.TotalSeconds) }
$Selected = @($Cases | Where-Object { Test-IsWanted $_.Id })
if ($IsQuickWalk) { $Selected = @($Selected | ForEach-Object { @{ Id = $_.Id; What = $_.What; Browsers = @('Chromium') } }) }

if (Use-Node24) {
    $needed = @(if (Test-NeedsBrowser 'Chromium', 'Chromium real') { 'chromium' }) + @(if (Test-NeedsBrowser 'Firefox', 'Firefox real') { 'firefox' })
    $install = Start-NodeTool 'navegadores' '@playwright/test/cli.js' (@('install') + $needed) 600
    $needsPrevious = Test-NeedsBrowser $Previous
    $chrome = if ($needsPrevious) { Get-PreviousChrome }
    $installed = Wait-Tool $install
    if (-not $installed.Passed) { Add-ToolCheck 'Navegadores de Playwright' $installed 'Error|Failed' }
    $version = if (-not $needsPrevious) { 'no hacía falta' } elseif ($chrome) { $chrome.Directory.Parent.Name } else { 'no disponible' }
    Write-Log "Chrome anterior: $version"

    Clear-Profiles
    try { Invoke-Walk $chrome }
    finally { Clear-Profiles }
    if (Test-Path $Profiles) { Add-Check 'FALLA' 'Perfiles de prueba' "no se pudieron borrar: $Profiles" }
    else { Add-Check 'OK' 'Perfiles de prueba' ($needsPrevious ? "borrados; el Chrome anterior es el $version" : 'borrados') }
}

exit (Complete-Report $watch.Elapsed.TotalSeconds)
