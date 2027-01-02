# Which cases a walk runs: all of them, the ones of -Casos or the two of -Rapido. The same for the three applications.

$QuickCases = 'US-001 QA-01', 'US-001 QA-07'

# Goes before anything is built: two options that contradict each other end the script with code 2.
# It receives the $PSBoundParameters of the script.
function Set-CaseSelection($Parameters) {
    $script:WantedCases = @()
    $script:IsListingCases = $false
    $script:IsQuickWalk = $Parameters.ContainsKey('Rapido') -and $Parameters['Rapido']
    $script:IsWholeWalk = -not $IsQuickWalk -and -not $Parameters.ContainsKey('Casos')
    if ($IsWholeWalk) { return }
    if ($IsQuickWalk -and $Parameters.ContainsKey('Casos')) {
        Write-Host '-Casos y -Rapido no se usan juntos.'
        exit 2
    }
    $script:WantedCases = if ($IsQuickWalk) { $QuickCases } else {
        @($Parameters['Casos'] -join ',' -split ',' | ForEach-Object { ($_.Trim() -replace '\s+', ' ').ToUpperInvariant() } |
                Where-Object { $_ } | Select-Object -Unique)
    }
    if (-not $WantedCases) {
        Write-Host '-Casos necesita al menos uno, como "US-001 QA-05,US-001 QA-07".'
        exit 2
    }
}

function Test-IsWanted([string] $Name) {
    if ($IsListingCases) {
        $KnownCases.Add($Name)
        return $false
    }
    return $IsWholeWalk -or $Name -in $WantedCases
}

# Goes through the walk without running any case, only to learn their names.
function Get-CaseNames([scriptblock] $Walk) {
    $script:KnownCases = [Collections.Generic.List[string]]::new()
    $script:IsListingCases = $true
    try { $null = & $Walk }
    finally { $script:IsListingCases = $false }
    return $KnownCases | Select-Object -Unique
}

# Says which wanted cases do not exist, and answers if there is any left to run.
function Confirm-CaseSelection([string[]] $Names) {
    if ($IsWholeWalk) { return $true }
    $WantedCases | Where-Object { $_ -notin $Names } | ForEach-Object { Add-Check 'FALLA' $_ 'no existe en este recorrido' }
    return @($WantedCases | Where-Object { $_ -in $Names }).Count -gt 0
}
