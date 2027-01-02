#Requires -Version 7.4
<#
.SYNOPSIS
Ejecuta las pruebas de Android en un emulador y recorre QA-01, 05, 06, 07, 12 y 19 de US-001 en la aplicación real.
.DESCRIPTION
Uso, desde la raíz del repositorio: pwsh scripts/android/recorrer.ps1
Enciende sin ventana el emulador WhiteLightPass_API_26 (Android 8) y lo apaga al final, sin guardar cambios.
Nunca usa un teléfono ni otro emulador, aunque estén conectados. Solo maneja la versión de desarrollo.
Se detiene si quedan menos de 5 GB libres en el disco de Windows o en el del emulador (ANDROID_AVD_HOME).
Termina con código 0 solo si todo pasó. El registro queda en scripts/registros/android-recorrer/, con los
textos de la pantalla y el logcat de cada caso que falle: la aplicación no permite capturas.
#>

. "$PSScriptRoot/../CheckReport.ps1"
. "$PSScriptRoot/Gradle.ps1"
. "$PSScriptRoot/Emulator.ps1"

# Phrase B of the test cases: "input text" cannot write the accent of phrase A, which AppFlowTest uses.
$Phrase = 'Siete faros miran al norte'
$TypePhrase = "input text $($Phrase -replace ' ', '%s')"
$EmptyList = 'Todavía no hay credenciales.'
$NotSaved = 'La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.'
$FillFolder = '/data/local/tmp/wlp-lleno'
# Seconds between the first file of the save and the end of the process.
$KillDelays = '0', '0.002', '0.004', '0.007', '0.01', '0.015', '0.02', '0.03', '0.05', '0.08'

$CreatePlaces = $null

function Test-Case([string] $Name, [string] $What, [scriptblock] $Steps) {
    $disk = Get-DiskObstacle
    if ($disk) { throw "Se detuvo antes de ${Name}: $disk" }
    Write-Log "`n##### $Name, a los $([int]$WalkClock.Elapsed.TotalSeconds) s"
    try { Add-Check 'OK' "$Name $What" ((& $Steps) -join '; ') }
    catch {
        Write-Log ($_ | Out-String)
        Add-Check 'FALLA' "$Name $What" $_.Exception.Message
        Save-Evidence $Name
    }
}

# For the cases that need the vault that QA-01 creates.
function Test-CaseWithVault([string] $Name, [string] $What, [scriptblock] $Steps) {
    if (Invoke-Shell "run-as $Package ls no_backup/vault.wlp 2>/dev/null") { Test-Case $Name $What $Steps }
    else { Add-Check 'SIN PROBAR' "$Name $What" 'QA-01 no creó la bóveda' }
}

function Start-App([string[]] $ExpectedTexts) {
    $null = Invoke-Shell $StartCommand
    return Wait-Text $ExpectedTexts
}

function Invoke-Tap([string] $Place) { $null = Invoke-Shell "input tap $Place" }

# Leaves the application as just installed.
function Reset-App { Assert-That 'se borran los datos de desarrollo' ((Invoke-Shell "pm clear $Package") -eq 'Success') }

# From the welcome to the warnings. The places do not change, so they are read only the first time.
function Open-Warnings {
    $screen = Start-App 'Crear bóveda'
    if (-not $script:CreatePlaces) {
        $welcome = Get-Place $screen 'Crear bóveda'
        Invoke-Tap $welcome
        $form = Wait-Text 'Crear la bóveda'
        Assert-Visible $form 'Ver la frase maestra', 'Ver la repetición', 'Crear', 'Volver'
        $null = Invoke-Shell "input tap $(Get-FieldPlace $form 0); $TypePhrase; input tap $(Get-FieldPlace $form 1); $TypePhrase"
        $create = Get-Place (Wait-Text 'Crear') 'Crear'
        Invoke-Tap $create
        $script:CreatePlaces = @{ Welcome = $welcome; First = Get-FieldPlace $form 0; Second = Get-FieldPlace $form 1; Create = $create }
    }
    else {
        $p = $CreatePlaces
        $null = Invoke-Shell ("input tap $($p.Welcome); input tap $($p.First); $TypePhrase; " +
            "input tap $($p.Second); $TypePhrase; input tap $($p.Create)")
    }
    return Wait-Text 'Aceptar'
}

function New-Vault {
    Invoke-Tap (Get-Place (Open-Warnings) 'Aceptar')
    $null = Wait-Text $EmptyList
}

function Open-Vault($Screen, [int] $Presses = 1) {
    $null = Invoke-Shell "input tap $(Get-FieldPlace $Screen 0); $TypePhrase"
    $button = Get-Place (Wait-Text 'Abrir') 'Abrir'
    $null = Invoke-Shell (@("input tap $button") * $Presses -join '; ')
    return Wait-Text $EmptyList
}

function Assert-Locked($Screen) {
    Assert-Visible $Screen 'Abrir la bóveda'
    Assert-Hidden $Screen 'Crear bóveda', 'Credenciales', $EmptyList
}

function Get-FreeKilobytes {
    Assert-That 'df dice cuánto queda' ((Invoke-Shell 'df -k /data') -match '(?m)^\S+\s+\d+\s+\d+\s+(\d+)\s+\d+%')
    return [int]$Matches[1]
}

# Reserves the space without writing it, so the disk of the PC does not fill. From big to small pieces.
# As root of the emulator: the user of adb reaches its quota long before the storage is full.
function Set-StorageFull {
    $null = Invoke-Shell ("su 0 mkdir -p $FillFolder; i=0; for s in 1073741824 104857600 10485760 1048576 65536 4096; do " +
        "while su 0 fallocate -l `$s $FillFolder/`$i 2>/dev/null; do i=`$((i+1)); done; su 0 rm -f $FillFolder/`$i; done") 120
    $probe = Invoke-Shell "run-as $Package dd if=/dev/zero of=cache/prueba bs=65536 count=1 2>&1; run-as $Package rm -f cache/prueba"
    Assert-That "la aplicación no puede guardar ni 64 KiB: $probe" ($probe -match 'No space left')
}

function Invoke-Walk {
    Test-Case 'QA-01' 'Crear la bóveda' {
        Reset-App
        Assert-Visible (Start-App 'Crear bóveda') 'WhiteLightPass', 'Guarda tus credenciales en una bóveda cifrada que solo tú puedes leer.'
        $warnings = Open-Warnings
        Assert-Visible $warnings 'Antes de crear la bóveda', 'Cancelar', 'Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.'
        Assert-That 'antes de aceptar no hay bóveda' (-not (Invoke-Shell "run-as $Package ls no_backup"))
        Invoke-Tap (Get-Place $warnings 'Aceptar')
        Assert-Visible (Wait-Text $EmptyList) 'Credenciales'
        $size = Invoke-Shell "run-as $Package stat -c %s no_backup/vault.wlp"
        Assert-That "la copia mide 1 MiB: $size" ($size -eq '1048576')
    }

    Test-CaseWithVault 'QA-06' 'No bloquear al pasar a otra aplicación' {
        $process = Get-AppProcess
        $null = Start-App $EmptyList
        $null = Invoke-Shell 'input keyevent KEYCODE_HOME'
        Wait-Until 'se ve la pantalla de inicio' { -not (Get-Screen) }
        $null = Start-App $EmptyList
        $null = Invoke-Shell 'am start -W -a android.settings.SETTINGS'
        Wait-Until 'se ven los ajustes' { -not (Get-Screen) }
        $null = Start-App $EmptyList
        $null = Invoke-Shell 'input keyevent KEYCODE_SLEEP'
        Wait-Until 'la pantalla se apaga' { (Invoke-Shell 'dumpsys power | grep mWakefulness=') -match 'Asleep|Dozing' }
        $null = Invoke-Shell 'input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard'
        Wait-Until 'la pantalla se enciende' { (Invoke-Shell 'dumpsys power | grep mWakefulness=') -match 'Awake' }
        $null = Wait-Text $EmptyList
        Assert-That 'es el mismo proceso' ($process -and (Get-AppProcess) -eq $process)
        'inicio, ajustes y pantalla apagada'
    }

    Test-CaseWithVault 'QA-05' 'Encontrarla cerrada si Android la cierra por falta de memoria' {
        $null = Start-App $EmptyList
        $null = Invoke-Shell 'input keyevent KEYCODE_HOME'
        # Android only ends it once it is really in the background.
        Wait-Until 'Android termina el proceso' { $null = Invoke-Shell "am kill --user 0 $Package"; -not (Get-AppProcess) }
        Assert-Locked (Start-App 'Abrir la bóveda')
        # The first one may only close the keyboard.
        Wait-Until 'atrás sale de la aplicación' {
            $null = Invoke-Shell 'input keyevent KEYCODE_BACK'
            $screen = Get-Screen
            Assert-Hidden $screen 'Credenciales', $EmptyList
            -not $screen
        }
        Assert-Locked (Start-App 'Abrir la bóveda')
    }

    Test-CaseWithVault 'QA-07' 'Abrir sin conexión' {
        try {
            # As root of the emulator: in Android 8, "svc wifi" fails for the user of adb.
            $null = Invoke-Shell 'su 0 svc wifi disable; su 0 svc data disable'
            Wait-Until 'el emulador queda sin red' { (Invoke-Shell 'dumpsys connectivity') -match 'Active default network: none' }
            $null = Invoke-Shell "am force-stop $Package"
            $null = Open-Vault (Start-App 'Abrir la bóveda') -Presses 3
        }
        finally { $null = Invoke-Shell 'su 0 svc wifi enable; su 0 svc data enable' }
        'con tres pulsaciones seguidas'
    }

    Test-Case 'QA-12' 'Avisar si la bóveda no se pudo guardar' {
        Reset-App
        $disk = Get-FreeDiskGigabytes $EmulatorDrive
        try {
            $warnings = Open-Warnings
            Set-StorageFull
            $before = Get-FreeKilobytes
            Invoke-Tap (Get-Place $warnings 'Aceptar')
            Assert-Visible (Wait-Text $NotSaved) 'Crear la bóveda'
            $after = Get-FreeKilobytes
            Assert-That "seguía lleno: $before y $after KB" ([Math]::Max($before, $after) -lt 1024)
            $null = Invoke-Shell "am force-stop $Package"
            Assert-Hidden (Start-App 'Crear bóveda') 'Abrir la bóveda'
        }
        finally { $null = Invoke-Shell "su 0 rm -rf $FillFolder" }
        New-Vault
        "quedaban $before KB; $EmulatorDrive bajó {0:0.0} GB" -f [Math]::Max(0, $disk - (Get-FreeDiskGigabytes $EmulatorDrive))
    }

    Test-Case 'QA-19' 'Sobrevivir a un cierre de golpe al crear' {
        $without = 0
        foreach ($delay in $KillDelays) {
            Reset-App
            $place = Get-Place (Open-Warnings) 'Aceptar'
            $process = Get-AppProcess
            # From inside the emulator and with the signal that "am force-stop" uses, which takes too long to start.
            $null = Invoke-Shell ("run-as $Package sh -c 'while [ ! -e no_backup/device.json.tmp ] && [ ! -e no_backup/device.json ]; " +
                "do :; done; sleep $delay; kill -9 $process' & input tap $place; wait")
            Assert-That "el proceso terminó, con $delay s" ((Get-AppProcess) -ne $process)
            $files = (Invoke-Shell "run-as $Package ls no_backup") -replace '\s+', ' '
            $screen = Start-App 'Crear bóveda', 'Abrir la bóveda'
            $hasVault = 'Abrir la bóveda' -cin (Get-VisibleTexts $screen)
            Write-Log "Con $delay s quedó: $files. Bóveda: $hasVault"
            if ($hasVault) { $null = Open-Vault $screen } else { $without++ }
        }
        Reset-App
        New-Vault
        $null = Invoke-Shell "am force-stop $Package"
        $null = Open-Vault (Start-App 'Abrir la bóveda')
        "$($KillDelays.Count) momentos: $without sin bóveda y $($KillDelays.Count - $without) con ella completa; y uno al ver la lista"
    }
}

function Test-InEmulator {
    # Gradle only installs where this variable says, even if there is a phone connected.
    $env:ANDROID_SERIAL = $Serial
    $results = "$AppOutputs/outputs/androidTest-results/connected"
    $run = Wait-Tool (Start-Gradle 'pruebas' @('connectedDebugAndroidTest', '--rerun') 420)
    $count = Get-TestCount $results
    $run.Passed = $run.Passed -and $count.Files -eq 1 -and $count.Passed -gt 0 -and $count.Failed -eq 0
    Add-ToolCheck 'Pruebas en el emulador' $run ' > .*FAILED|^e: |What went wrong' "$($count.Passed) pasan, $($count.Skipped) se saltan"
}

function Install-App {
    $folder = Join-Path $RepositoryRoot "$AppOutputs/outputs/apk/debug"
    $name = (Get-Content "$folder/output-metadata.json" -Raw | ConvertFrom-Json).applicationId
    # Without its own identifier, it would be the real application.
    Assert-That "el APK es el de desarrollo: $name" ($name -ceq $Package)
    $install = Invoke-Adb @('install', '-r', '-t', "$folder/app-debug.apk") 120
    Assert-That "se instala: $($install.Errors)" ($install.Text -match 'Success')
}

Start-Report 'android-recorrer'
$obstacle = Get-EmulatorObstacle
if ($obstacle) { Add-Check 'SIN PROBAR' 'Emulador' $obstacle }
elseif (Use-Jdk21) {
    $emulator = Start-Emulator
    try {
        # The emulator turns on while Gradle builds.
        $build = Wait-Tool (Start-Gradle 'build' @('assembleDebug', 'assembleDebugAndroidTest') 420)
        Add-ToolCheck 'Compilar' $build '^e: |What went wrong'
        if ($build.Passed) {
            Wait-Emulator $emulator
            Add-Check 'OK' 'Emulador' "$AvdName, encendido a los $([int]$WalkClock.Elapsed.TotalSeconds) s"
            Test-InEmulator
            Install-App
            Invoke-Walk
        }
    }
    catch {
        Write-Log ($_ | Out-String)
        Add-Check 'FALLA' 'Recorrido' $_.Exception.Message
    }
    finally { Stop-Emulator $emulator }
}

exit (Complete-Report $WalkClock.Elapsed.TotalSeconds)
