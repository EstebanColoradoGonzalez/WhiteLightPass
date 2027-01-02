#Requires -Version 7.4
# Puts another window in front of a browser and then the browser again (QA-06). e2e/killed-browser.ts uses it.
# The browser is the one that was started with that folder as its profile, which nobody else uses.
# In Firefox, Playwright makes the page believe that it is always in sight, so there it cannot be asked to notice.
param([Parameter(Mandatory)] [string] $ProfileFolder, [switch] $IsAlwaysInSight)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/../windows/AppWindow.ps1"
function Write-Log([string] $Text) { Write-Host $Text }

$ids = @(Get-CimInstance Win32_Process | Where-Object {
        $_.ProcessId -ne $PID -and "$($_.CommandLine)".Contains($ProfileFolder) -and $_.Name -match '^(chrome|msedge|firefox)\.exe$'
    } | ForEach-Object ProcessId)
# The page writes in its title if it is in sight, so that its window can be told from the others that a browser
# opens, and so that it can be known that it noticed.
$window = $null
Wait-Until 'el navegador tiene la ventana de la página' {
    $script:window = $Automation::RootElement.FindAll([System.Windows.Automation.TreeScope]::Children,
        [System.Windows.Automation.Condition]::TrueCondition) | Where-Object {
        $_.Current.ProcessId -in $ids -and $_.Current.Name -match '^(visible|hidden)\b' } | Select-Object -First 1
    $window
}
$browser = [IntPtr]$window.Current.NativeWindowHandle

function Test-Page([string] $State) { $IsAlwaysInSight -or $window.Current.Name -match "^$State\b" }

function Set-Front([IntPtr] $Window, [string] $What) {
    Wait-Until $What {
        if (-not [NativeWindow]::SetForegroundWindow($Window)) {
            # Windows does not let a program take the front from another, but a window that is restored gets it.
            $null = [NativeWindow]::ShowWindow($Window, 6)
            $null = [NativeWindow]::ShowWindow($Window, 9)
        }
        [Windows.Forms.Application]::DoEvents()
        [NativeWindow]::GetForegroundWindow() -eq $Window
    }
}

$other = [Windows.Forms.Form]@{ Text = 'Otra ventana del recorrido' }
try {
    Set-Front $browser 'el navegador está al frente'
    $other.Show()
    $other.Activate()
    Set-Front $other.Handle 'otra ventana pasa al frente'
    # A browser that is still starting may ignore the order or undo it, so it is given until it is done.
    Wait-Until 'el navegador se minimiza y la página lo nota' {
        if (-not [NativeWindow]::IsIconic($browser)) { $null = [NativeWindow]::ShowWindow($browser, 6) }
        [NativeWindow]::IsIconic($browser) -and (Test-Page 'hidden')
    }
    Wait-Until 'el navegador vuelve al frente y la página lo nota' {
        if ([NativeWindow]::IsIconic($browser)) { $null = [NativeWindow]::ShowWindow($browser, 9) }
        $null = [NativeWindow]::SetForegroundWindow($browser)
        [NativeWindow]::GetForegroundWindow() -eq $browser -and (Test-Page 'visible')
    }
}
catch {
    throw "$($_.Exception.Message); minimizado: $([NativeWindow]::IsIconic($browser)); título: '$($window.Current.Name)'"
}
finally { $other.Dispose() }
