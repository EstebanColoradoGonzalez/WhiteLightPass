# One line per check on the screen. Everything else goes to a log that Git ignores.

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8

function Start-Report([string] $Name) {
    $script:RepositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
    $script:ReportFolder = Join-Path $RepositoryRoot "scripts/registros/$Name"
    $script:ReportResults = [Collections.Generic.List[string]]::new()
    New-Item -ItemType Directory -Force $ReportFolder | Out-Null
    # Only this script writes here: what is left is from its previous run.
    Get-ChildItem $ReportFolder -File | Remove-Item -Force
    $script:ReportLog = Join-Path $ReportFolder 'registro.log'
    Write-Log "$Name, $(Get-Date -Format s), PowerShell $($PSVersionTable.PSVersion)"
}

function Write-Log([string] $Text) {
    Add-Content -LiteralPath $ReportLog -Value $Text -Encoding utf8
}

function Add-Check {
    param([ValidateSet('OK', 'FALLA', 'SIN PROBAR')] [string] $Result, [string] $Name, [string] $Detail)
    $ReportResults.Add($Result)
    $line = '{0,-10} {1}{2}' -f $Result, $Name, $(if ($Detail) { ": $Detail" })
    Write-Host $line
    Write-Log $line
}

# Returns the exit code: 0 only if there was something to check and all of it passed.
function Complete-Report([double] $Seconds) {
    $passed = @($ReportResults | Where-Object { $_ -eq 'OK' }).Count
    $isGreen = $passed -gt 0 -and $passed -eq $ReportResults.Count
    $summary = 'RESULTADO: {0}. {1} de {2} comprobaciones pasaron, en {3:0} s. Registro: {4}' -f `
        $(if ($isGreen) { 'EN VERDE' } else { 'EN ROJO' }), $passed, $ReportResults.Count, $Seconds, $ReportLog
    Write-Host $summary
    Write-Log $summary
    return $(if ($isGreen) { 0 } else { 1 })
}

# Starts a program whose output goes to its own file, so that several can run at once.
# It runs in the root of the repository, or in the folder given, which starts there.
function Start-Tool([string] $Name, [string[]] $Arguments, [int] $LimitSeconds, [string] $Program = 'dotnet', [string] $Folder = '.') {
    $output = Join-Path $ReportFolder "$Name.log"
    $options = @{
        FilePath = $Program; ArgumentList = $Arguments; WorkingDirectory = Join-Path $RepositoryRoot $Folder; PassThru = $true
        NoNewWindow = $true; RedirectStandardOutput = $output; RedirectStandardError = "$output.err"
        # English, because the findings are read from the output. No nodes stay alive holding the files.
        Environment = @{ DOTNET_CLI_UI_LANGUAGE = 'en'; MSBUILDDISABLENODEREUSE = '1' }
    }
    $process = Start-Process @options
    $null = $process.Handle  # Without it, .NET does not keep the exit code.
    return [pscustomobject]@{ Name = $Name; Process = $process; Output = $output; Limit = $LimitSeconds }
}

# Waits for the program, or ends it if it goes over its limit, and returns what it said.
function Wait-Tool($Tool) {
    $process = $Tool.Process
    $left = $Tool.Limit * 1000 - ((Get-Date) - $process.StartTime).TotalMilliseconds
    $isOnTime = $process.WaitForExit([int][Math]::Max(0, $left))
    if (-not $isOnTime) {
        $process.Kill($true)
        $process.WaitForExit()
    }

    $text = (Get-Content $Tool.Output, "$($Tool.Output).err" -Raw -ErrorAction Ignore) -join "`n"
    Write-Log "`n##### $($Tool.Name): código $($process.ExitCode)`n$text"
    return [pscustomobject]@{
        IsOnTime = $isOnTime
        Passed = $isOnTime -and $process.ExitCode -eq 0
        Seconds = ($process.ExitTime - $process.StartTime).TotalSeconds
        Text = $text
    }
}

# The lines that say what failed, without repeating them. The rest is in the log.
function Get-Findings([string] $Text, [string] $Pattern) {
    $root = [regex]::Escape($RepositoryRoot + [IO.Path]::DirectorySeparatorChar)
    return @($Text -split '\r?\n' | Where-Object { $_ -match $Pattern } |
        ForEach-Object { ($_ -replace $root, '' -replace '\s\[[^\]]+proj[^\]]*\]$', '').Trim() } | Select-Object -Unique -First 5)
}

function Add-ToolCheck([string] $Name, $Run, [string] $Pattern, [string] $Detail) {
    $time = '{0:0} s' -f $Run.Seconds
    if ($Run.Passed) {
        Add-Check 'OK' $Name ((@($Detail, $time) | Where-Object { $_ }) -join ', ')
        return
    }

    $reason = if (-not $Run.IsOnTime) { "se detuvo por pasar de su límite, $time" } else {
        $findings = Get-Findings $Run.Text $Pattern
        if ($findings) { "`n           " + ($findings -join "`n           ") } else { 'mira el registro' }
    }
    Add-Check 'FALLA' $Name $reason
}
