#Requires -Version 7.4
<#
.SYNOPSIS
Compila la aplicación de Windows y comprueba el formato, el lint y todas las pruebas.
.DESCRIPTION
Uso, desde la raíz del repositorio: pwsh scripts/windows/verificar.ps1
Termina con código 0 solo si todo pasó. El registro queda en scripts/registros/windows-verificar/.
#>

. "$PSScriptRoot/../CheckReport.ps1"

$solution = 'WhiteLightPassDesktop/WhiteLightPassDesktop.slnx'
$compilerError = ':?\s(error|warning) \w+:|error MSB'
$watch = [Diagnostics.Stopwatch]::StartNew()
Start-Report 'windows-verificar'

# The build goes first and alone: the others read what it writes in obj/.
$build = Wait-Tool (Start-Tool 'build' @('build', $solution, '-p:Platform=x64') 180)
Add-ToolCheck 'Build' $build $compilerError 'sin advertencias ni errores'

if ($build.Passed) {
    # Together, these two are "dotnet format --verify-no-changes". The build also runs the analyzers.
    $format = Start-Tool 'formato' @('format', 'whitespace', $solution, '--verify-no-changes', '--no-restore') 120
    $style = Start-Tool 'lint-estilo' @('format', 'style', $solution, '--verify-no-changes', '--no-restore') 120
    $analyzers = Start-Tool 'lint-analizadores' @('format', 'analyzers', $solution, '--verify-no-changes', '--no-restore') 120
    $tests = Start-Tool 'pruebas' @('test', '--project', 'WhiteLightPassDesktop/Tests', '--no-build') 120

    Add-ToolCheck 'Formato' (Wait-Tool $format) $compilerError
    Add-ToolCheck 'Lint, estilo' (Wait-Tool $style) $compilerError
    Add-ToolCheck 'Lint, analizadores' (Wait-Tool $analyzers) $compilerError

    $run = Wait-Tool $tests
    $counts = @{}
    foreach ($name in 'total', 'failed', 'succeeded', 'skipped') {
        $counts[$name] = if ($run.Text -match "(?m)^\s*${name}: (\d+)") { [int]$Matches[1] } else { 0 }
    }
    # Zero tests is not a success, whatever the exit code says.
    $run.Passed = $run.Passed -and $counts.succeeded -gt 0 -and $counts.failed -eq 0
    Add-ToolCheck 'Pruebas' $run '^\s*failed |error' "$($counts.succeeded) pasan, $($counts.skipped) se saltan"
}
else {
    'Formato', 'Lint', 'Pruebas' | ForEach-Object { Add-Check 'SIN PROBAR' $_ 'primero tiene que compilar' }
}

exit (Complete-Report $watch.Elapsed.TotalSeconds)
