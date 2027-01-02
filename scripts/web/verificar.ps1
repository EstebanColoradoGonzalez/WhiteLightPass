#Requires -Version 7.4
<#
.SYNOPSIS
Comprueba el formato, el lint, las pruebas y el build de la web.
.DESCRIPTION
Uso, desde la raíz del repositorio: pwsh scripts/web/verificar.ps1
No abre ningún navegador. Usa Node.js 24 solo mientras corre: no cambia la versión activa de nvm.
Termina con código 0 solo si todo pasó. El registro queda en scripts/registros/web-verificar/.
#>

. "$PSScriptRoot/../CheckReport.ps1"
. "$PSScriptRoot/Node24.ps1"

$watch = [Diagnostics.Stopwatch]::StartNew()
Start-Report 'web-verificar'

if (Use-Node24) {
    $typeError = 'error TS\d+|\[ERROR\]'
    # None reads what another writes, so they run at once.
    $format = Start-NodeTool 'formato' 'prettier/bin/prettier.cjs' @('--check', '.') 120
    $lint = Start-NodeTool 'lint' '@angular/cli/bin/ng.js' @('lint', '--max-warnings', '0') 180
    $types = Start-NodeTool 'tipos-e2e' 'typescript/bin/tsc' @('-p', 'tsconfig.e2e.json') 120
    $build = Start-NodeTool 'build' '@angular/cli/bin/ng.js' @('build') 180
    $tests = Start-NodeTool 'pruebas' '@angular/cli/bin/ng.js' @('test', '--no-watch') 240

    Add-ToolCheck 'Formato, Prettier' (Wait-Tool $format) '^\[(warn|error)\]'
    Add-ToolCheck 'Lint, ESLint' (Wait-Tool $lint) '\s(error|warning)\s'
    Add-ToolCheck 'Tipos de e2e/' (Wait-Tool $types) $typeError

    $run = Wait-Tool $build
    # A warning, such as a size over the budget, also counts.
    $run.Passed = $run.Passed -and $run.Text -notmatch '\[WARNING\]'
    Add-ToolCheck 'Build' $run "$typeError|\[WARNING\]" 'sin advertencias ni errores'

    $run = Wait-Tool $tests
    $counts = @{}
    foreach ($name in 'passed', 'failed', 'skipped') {
        $counts[$name] = if ($run.Text -match "(?m)^\s*Tests\s.*?(\d+) $name") { [int]$Matches[1] } else { 0 }
    }
    # Zero tests is not a success, whatever the exit code says.
    $run.Passed = $run.Passed -and $counts.passed -gt 0 -and $counts.failed -eq 0
    Add-ToolCheck 'Pruebas' $run "^\s*FAIL |$typeError" "$($counts.passed) pasan, $($counts.skipped) se saltan"
}

exit (Complete-Report $watch.Elapsed.TotalSeconds)
