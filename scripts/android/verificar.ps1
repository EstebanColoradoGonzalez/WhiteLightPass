#Requires -Version 7.4
<#
.SYNOPSIS
Comprueba el formato, el lint y las pruebas de Android en el PC, y construye los dos APK.
.DESCRIPTION
Uso, desde la raíz del repositorio: pwsh scripts/android/verificar.ps1
No necesita teléfono ni emulador. Usa el JDK 21 solo mientras corre.
Termina con código 0 solo si todo pasó. El registro queda en scripts/registros/android-verificar/.
#>

. "$PSScriptRoot/../CheckReport.ps1"
. "$PSScriptRoot/Gradle.ps1"

$watch = [Diagnostics.Stopwatch]::StartNew()
Start-Report 'android-verificar'

function Add-TaskCheck([string] $Name, [string] $Task, [string] $Pattern, [string] $Detail) {
    $result = Get-TaskResult $run.Text $Task
    $shown = switch ($result) {
        'OK' { $Detail }
        'SIN PROBAR' { 'otra tarea lo impidió' }
        'FALLA' {
            $findings = Get-Findings $run.Text $Pattern
            if ($findings) { "`n           " + ($findings -join "`n           ") } else { 'mira el registro' }
        }
    }
    Add-Check $result $Name $shown
}

if (Use-Jdk21) {
    # One Gradle for everything: it runs at the same time what can be, and two would wait for each other.
    # --rerun repeats the tests even if nothing changed.
    $tasks = 'ktlintCheck', 'lintDebug', 'assembleDebug', 'assembleDebugAndroidTest', 'testDebugUnitTest', '--rerun'
    $run = Wait-Tool (Start-Gradle 'gradle' $tasks 600)
    if (-not $run.IsOnTime) { Add-Check 'FALLA' 'Gradle' 'se detuvo por pasar de su límite' }

    $compilerError = '^e: '
    Add-TaskCheck 'Compilar' 'compileDebugKotlin' $compilerError
    Add-TaskCheck 'APK de la aplicación' 'assembleDebug' $compilerError
    Add-TaskCheck 'APK de las pruebas' 'assembleDebugAndroidTest' $compilerError
    Add-TaskCheck 'Formato, ktlint' 'ktlintCheck' '\.kts?:\d+:\d+'
    Add-TaskCheck 'Android Lint' 'lintDebug' ': (Error|Warning): '

    $count = Get-TestCount "$AppOutputs/test-results/testDebugUnitTest"
    $tests = "$($count.Passed) pasan, $($count.Skipped) se saltan"
    if ((Get-TaskResult $run.Text 'testDebugUnitTest') -eq 'OK' -and ($count.Passed -eq 0 -or $count.Failed -gt 0)) {
        Add-Check 'FALLA' 'Pruebas en el PC' "$tests, $($count.Failed) fallan"
    }
    else { Add-TaskCheck 'Pruebas en el PC' 'testDebugUnitTest' ' > .* FAILED$' $tests }

    # Whatever is not in the list above, such as a problem of the project itself.
    if (-not $run.Passed -and 'FALLA' -notin $ReportResults) { Add-Check 'FALLA' 'Gradle' 'terminó con error; mira el registro' }
}

exit (Complete-Report $watch.Elapsed.TotalSeconds)
