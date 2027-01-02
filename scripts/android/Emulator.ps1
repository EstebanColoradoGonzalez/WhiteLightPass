# Handles one emulator, always by its name. Never touches a phone or an emulator that was already on.

$AvdName = 'WhiteLightPass_API_26'
# Not one of the first, which other emulators take.
$Port = 5640
$Serial = "emulator-$Port"
$Package = 'com.estebancoloradogonzalez.whitelightpassmobile.debug'
$Activity = "$Package/com.estebancoloradogonzalez.whitelightpassmobile.MainActivity"

$MinFreeDiskGigabytes = 5
$MinFreeMemoryGigabytes = 4

$Sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$Adb = Join-Path $Sdk 'platform-tools\adb.exe'
$EmulatorProgram = Join-Path $Sdk 'emulator\emulator.exe'
$WalkClock = [Diagnostics.Stopwatch]::StartNew()
$WalkLimitSeconds = 1200

# Where the emulator writes: its own folder, if the variable says one, or the one of the user.
$EmulatorDrive = [IO.Path]::GetPathRoot($(if ($env:ANDROID_AVD_HOME) { $env:ANDROID_AVD_HOME } else { $env:USERPROFILE }))
# The memory file of Windows is in the system drive and grows while the emulator and Gradle run.
$WatchedDrives = @([IO.Path]::GetPathRoot($env:SystemRoot), $EmulatorDrive) | Sort-Object -Unique

function Get-FreeDiskGigabytes([string] $Drive) { return [IO.DriveInfo]::new($Drive).AvailableFreeSpace / 1GB }

function Get-DiskObstacle {
    foreach ($drive in $WatchedDrives) {
        $disk = Get-FreeDiskGigabytes $drive
        if ($disk -lt $MinFreeDiskGigabytes) { return '{0} tiene {1:0.0} GB libres y hacen falta {2}' -f $drive, $disk, $MinFreeDiskGigabytes }
    }
}

# Runs adb with a limit, so a stuck emulator cannot stop the script for ever.
function Invoke-AdbRaw([string[]] $Arguments, [int] $LimitSeconds = 60) {
    if ($WalkClock.Elapsed.TotalSeconds -gt $WalkLimitSeconds) { throw "El recorrido pasó de su límite de $WalkLimitSeconds s" }
    $start = [Diagnostics.ProcessStartInfo]@{
        FileName = $Adb; UseShellExecute = $false; CreateNoWindow = $true
        RedirectStandardOutput = $true; RedirectStandardError = $true
        StandardOutputEncoding = [Text.Encoding]::UTF8; StandardErrorEncoding = [Text.Encoding]::UTF8
    }
    $Arguments | ForEach-Object { $start.ArgumentList.Add($_) }
    $process = [Diagnostics.Process]::Start($start)
    $output = $process.StandardOutput.ReadToEndAsync()
    $errors = $process.StandardError.ReadToEndAsync()
    if (-not $process.WaitForExit($LimitSeconds * 1000)) {
        $process.Kill($true)
        throw "adb no respondió en $LimitSeconds s: $($Arguments -join ' ')"
    }
    return [pscustomobject]@{ ExitCode = $process.ExitCode; Text = $output.Result; Errors = $errors.Result }
}

# Only for the emulator of this script.
function Invoke-Adb([string[]] $Arguments, [int] $LimitSeconds = 60) {
    return Invoke-AdbRaw (@('-s', $Serial) + $Arguments) $LimitSeconds
}

function Invoke-Shell([string] $Command, [int] $LimitSeconds = 60) {
    return (Invoke-Adb @('shell', $Command) $LimitSeconds).Text.Trim()
}

function Wait-Until([string] $What, [scriptblock] $Condition, [int] $LimitSeconds = 30) {
    $limit = [Diagnostics.Stopwatch]::StartNew()
    while (-not (& $Condition)) {
        if ($limit.Elapsed.TotalSeconds -gt $LimitSeconds) { throw "No ocurrió en $LimitSeconds s: $What" }
        Start-Sleep -Milliseconds 200
    }
}

function Assert-That([string] $What, [bool] $Condition) {
    if (-not $Condition) { throw "No se cumple: $What" }
}

# Answers why the emulator cannot be started, or nothing if it can.
function Get-EmulatorObstacle {
    foreach ($program in $Adb, $EmulatorProgram) {
        if (-not (Test-Path $program)) { return "falta $program" }
    }
    if ($AvdName -notin @(& $EmulatorProgram -list-avds)) { return "falta el emulador $AvdName" }
    $disk = Get-DiskObstacle
    if ($disk) { return $disk }
    $memory = (Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory / 1MB
    if ($memory -lt $MinFreeMemoryGigabytes) { return 'hay {0:0.0} GB de memoria libre y hacen falta {1}' -f $memory, $MinFreeMemoryGigabytes }

    # Hidden and apart: the server stays alive, and would keep the output of this script open.
    Start-Process $Adb 'start-server' -WindowStyle Hidden -PassThru | ForEach-Object { $null = $_.WaitForExit(30000) }
    # adb does not list an emulator that is still turning on, but its ports are already taken.
    $isTaken = Get-NetTCPConnection -LocalPort $Port, ($Port + 1) -State Listen -ErrorAction Ignore
    if ($isTaken -or (Invoke-AdbRaw 'devices').Text -match "(?m)^$Serial\s") { return "el puerto $Port ya lo usa otro emulador, que no es de este script" }
}

# -read-only and -no-snapshot: whatever happens in it is lost when it goes off.
function Start-Emulator {
    $options = '-avd', $AvdName, '-port', "$Port", '-read-only', '-no-snapshot', '-no-window', '-no-audio', '-no-boot-anim',
        '-gpu', 'swiftshader_indirect'
    return Start-Tool 'emulador' $options 1200 -Program $EmulatorProgram
}

function Wait-Emulator($Tool) {
    Wait-Until 'el emulador termina de encender' {
        if ($Tool.Process.HasExited) { throw "El emulador se cerró solo. Mira $($Tool.Output)" }
        (Invoke-Shell 'getprop sys.boot_completed; pm path android') -match '(?s)^1\s+package:'
    } 240
    $name = (Invoke-Adb @('emu', 'avd', 'name')).Text
    Assert-That "el emulador es $AvdName" ($name -match "(?m)^$AvdName\s*$")
    # Without animations, each screen can be read as soon as it changes.
    $null = Invoke-Shell ('window_animation_scale', 'transition_animation_scale', 'animator_duration_scale' |
            ForEach-Object { "settings put global $_ 0" } | Join-String -Separator '; ')
}

function Stop-Emulator($Tool) {
    if ($Tool.Process.HasExited) { return }
    try { $null = Invoke-Adb @('emu', 'kill') 15 } catch { Write-Log "No se apagó con adb: $($_.Exception.Message)" }
    if (-not $Tool.Process.WaitForExit(30000)) { $Tool.Process.Kill($true) }
}

# The texts that are on the screen and where. It reads them without writing in the emulator, which may be full.
function Get-Screen {
    for ($attempt = 1; $attempt -le 5; $attempt++) {
        $text = (Invoke-Adb @('exec-out', 'uiautomator', 'dump', '/dev/tty')).Text
        if ($text -match '(?s)<hierarchy.*</hierarchy>') {
            $nodes = ([xml]$Matches[0]).SelectNodes('//node') | Where-Object { $_.GetAttribute('package') -eq $Package }
            return @($nodes | ForEach-Object {
                    $null = $_.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]'
                    [pscustomobject]@{
                        Text = $_.GetAttribute('text'); Description = $_.GetAttribute('content-desc')
                        IsField = $_.class -eq 'android.widget.EditText'
                        X = [int](([int]$Matches[1] + [int]$Matches[3]) / 2); Y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
                    }
                })
        }
    }
    throw "No se pudo leer la pantalla: $text"
}

function Get-VisibleTexts($Screen) {
    # Empty when another application is in front.
    return @($Screen | Where-Object { $_ } | ForEach-Object { $_.Text; $_.Description } | Where-Object { $_ } | Select-Object -Unique)
}

# Waits until one of the texts is there, and returns the whole screen.
function Wait-Text([string[]] $Texts, [int] $LimitSeconds = 30) {
    $limit = [Diagnostics.Stopwatch]::StartNew()
    do {
        $screen = Get-Screen
        $visible = Get-VisibleTexts $screen
        if ($Texts | Where-Object { $_ -cin $visible }) { return $screen }
    } while ($limit.Elapsed.TotalSeconds -lt $LimitSeconds)
    throw "No apareció '$($Texts -join "' ni '")' en $LimitSeconds s. En pantalla: $($visible -join ' | ')"
}

function Assert-Visible($Screen, [string[]] $Texts) {
    $visible = Get-VisibleTexts $Screen
    foreach ($text in $Texts) { Assert-That "se ve '$text'" ($text -cin $visible) }
}

function Assert-Hidden($Screen, [string[]] $Texts) {
    $visible = Get-VisibleTexts $Screen
    foreach ($text in $Texts) { Assert-That "no se ve '$text'" ($text -cnotin $visible) }
}

function Get-Place($Screen, [string] $Text) {
    $node = $Screen | Where-Object { $_.Text -ceq $Text -or $_.Description -ceq $Text } | Select-Object -First 1
    if (-not $node) { throw "No está '$Text'" }
    return "$($node.X) $($node.Y)"
}

function Get-FieldPlace($Screen, [int] $Index) {
    $fields = @($Screen | Where-Object IsField)
    Assert-That "hay un campo $($Index + 1)" ($fields.Count -gt $Index)
    return "$($fields[$Index].X) $($fields[$Index].Y)"
}

# What touching the icon does, also when the application is in the background.
$StartCommand = "am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $Activity"

function Get-AppProcess { return Invoke-Shell "pidof $Package" }

function Save-Evidence([string] $Name) {
    try { Get-VisibleTexts (Get-Screen) | Set-Content (Join-Path $ReportFolder "$Name-pantalla.txt") }
    catch { Write-Log "No se pudo leer la pantalla: $($_.Exception.Message)" }
    try { (Invoke-Adb @('logcat', '-d', '-t', '2000')).Text | Set-Content (Join-Path $ReportFolder "$Name-logcat.txt") }
    catch { Write-Log "No se pudo leer logcat: $($_.Exception.Message)" }
}
