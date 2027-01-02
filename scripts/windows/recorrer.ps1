#Requires -Version 7.4
<#
.SYNOPSIS
Maneja la ventana real de Windows y comprueba QA-01, 05, 06, 07, 13, 15, 16, 18 y 20 de US-001.
.DESCRIPTION
Uso, desde la raíz del repositorio:
  pwsh scripts/windows/recorrer.ps1                                       todos los casos
  pwsh scripts/windows/recorrer.ps1 -Casos "US-001 QA-05,US-001 QA-07"    solo esos; si necesitan una bóveda, la crea antes
  pwsh scripts/windows/recorrer.ps1 -Rapido                               solo crear la bóveda y abrirla
No uses el teclado ni el ratón mientras corre: la ventana pasa al frente y el puntero se mueve un momento.
Solo usa la versión Debug, con una carpeta de datos nueva que borra al final. Nunca usa la bóveda real.
Termina con código 0 solo si todo pasó. El registro queda en scripts/registros/windows-recorrer/,
con una captura por cada caso que falle.
#>
[CmdletBinding()]
param([string[]] $Casos, [switch] $Rapido)

. "$PSScriptRoot/../CheckReport.ps1"
. "$PSScriptRoot/../CaseSelection.ps1"
. "$PSScriptRoot/AppWindow.ps1"

$SuffixVariable = 'WLP_DEBUG_SUFFIX'
$PhraseA = 'Canción verde bajo la lluvia 27'
$PhraseB = 'Siete faros miran al norte'
$EmptyList = 'Todavía no hay credenciales.'
$Incorrect = 'La frase maestra no es correcta. Vuelve a intentarlo.'
$Tampered = 'La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.'

$watch = [Diagnostics.Stopwatch]::StartNew()
$suffix = "recorrido$(Get-Date -Format 'yyyyMMddHHmmss')$PID"
$DataFolder = Join-Path $env:LOCALAPPDATA "WhiteLightPass Debug $suffix"
$VaultCopy = Join-Path $DataFolder 'vault.wlp'
$TempFolder = Join-Path ([IO.Path]::GetTempPath()) "wlp-$suffix"
$AppEnvironment = @{ $SuffixVariable = $suffix; TEMP = $TempFolder; TMP = $TempFolder }
$CreationCase = 'US-001 QA-01'
$CreationMoment = 'creación'
$NetworkUse = [Collections.Generic.List[object]]::new()

function Test-Case([string] $Name, [string] $What, [scriptblock] $Steps, [switch] $NeedsVault) {
    if (-not (Test-IsWanted $Name)) { return }
    Write-Log "`n##### $Name"
    try {
        if ($NeedsVault -and -not (Test-Path $VaultCopy)) { New-Vault }
        $detail = & $Steps
        Add-Check 'OK' "$Name $What" ($detail -join '; ')
    }
    catch {
        Write-Log ($_ | Out-String)
        Add-Check 'FALLA' "$Name $What" $_.Exception.Message
        try {
            Save-Screenshot $Name
            Write-Log "En pantalla: $(@(Get-VisibleNames) -join ' | ')"
        }
        catch { Write-Log "No se pudo capturar la ventana: $($_.Exception.Message)" }
    }
    finally {
        if ($App -and -not $App.HasExited) {
            $App.Kill()
            $App.WaitForExit()
        }
    }
}

# Every case but the first needs the vault that the first one creates. If that one was not chosen, it is created here.
function Test-CaseWithVault([string] $Name, [string] $What, [scriptblock] $Steps) {
    if ((Test-IsWanted $CreationCase) -and (Test-IsWanted $Name) -and -not (Test-Path $VaultCopy)) {
        Add-Check 'SIN PROBAR' "$Name $What" "$CreationCase no creó la bóveda"
        return
    }
    Test-Case $Name $What $Steps -NeedsVault
}

function New-Vault {
    Start-App 'WhiteLightPass'
    Invoke-Button 'Crear bóveda'
    Set-Field 'Frase maestra' $PhraseA
    Set-Field 'Repetir la frase maestra' $PhraseA
    Invoke-Button 'Crear'
    Invoke-Button 'Aceptar'
    Wait-Text $EmptyList 30
    Close-App $CreationMoment
}

function Open-Vault {
    Start-App 'Abrir la bóveda'
    Set-Field 'Frase maestra' $PhraseA
    Invoke-Button 'Abrir'
    Wait-Text $EmptyList
}

# Names, sizes and dates only: the content of the real vault is never read.
function Get-FolderState([string] $Name) {
    $folder = Join-Path $env:LOCALAPPDATA $Name
    # Without this, -Recurse would look for that name in every folder.
    if (-not (Test-Path -LiteralPath $folder)) { return "no existe" }
    $files = Get-ChildItem -LiteralPath $folder -Recurse -File -Force
    return @($files | ForEach-Object { "$($_.FullName) $($_.Length) $($_.LastWriteTimeUtc.Ticks)" }) -join "`n"
}

function Test-Contains([byte[]] $Content, [byte[]] $Wanted) {
    $latin = [Text.Encoding]::Latin1
    return $latin.GetString($Content).Contains($latin.GetString($Wanted), [StringComparison]::Ordinal)
}

function Find-Word([string] $Word, [string[]] $Folders) {
    foreach ($file in Get-ChildItem $Folders -Recurse -File -Force) {
        $content = [IO.File]::ReadAllBytes($file.FullName)
        foreach ($encoding in [Text.Encoding]::UTF8, [Text.Encoding]::Unicode, [Text.Encoding]::BigEndianUnicode) {
            if (Test-Contains $content $encoding.GetBytes($Word)) { "'$Word' en $($file.Name)" }
        }
    }
}

# Builds Debug and refuses a program that could open the real vault.
function Get-DebugProgram {
    $project = 'WhiteLightPassDesktop/App/App.csproj'
    $debug = @('-p:Platform=x64', '-p:Configuration=Debug')
    $build = Wait-Tool (Start-Tool 'build' (@('build', $project) + $debug) 180)
    Add-ToolCheck 'Compilar Debug' $build ':?\s(error|warning) \w+:|error MSB'
    if (-not $build.Passed) { return }

    $folder = (Wait-Tool (Start-Tool 'carpeta' (@('msbuild', $project, '-getProperty:TargetDir') + $debug) 60)).Text.Trim()
    $code = [IO.File]::ReadAllBytes((Join-Path $folder 'WhiteLightPass.dll'))
    if (Test-Contains $code ([Text.Encoding]::Unicode.GetBytes($SuffixVariable))) {
        return Join-Path $folder 'WhiteLightPass.exe'
    }
    Add-Check 'FALLA' 'Versión de desarrollo' 'el programa no separa sus datos; no se inició, para no tocar la bóveda real'
}

function Invoke-Walk {
    Test-Case 'US-001 QA-01' 'Crear la bóveda' {
        Start-App 'WhiteLightPass'
        Assert-That 'la ventana se titula WhiteLightPass' ($App.MainWindowTitle -ceq 'WhiteLightPass')
        # WM_GETICON, for the small one of the window and the big one of the taskbar.
        foreach ($kind in 0, 1) { Assert-That "la ventana tiene su icono $kind" ([NativeWindow]::SendMessageW($App.MainWindowHandle, 0x7F, $kind, 0) -ne 0) }
        Assert-Visible 'Guarda tus credenciales en una bóveda cifrada que solo tú puedes leer.', 'Crear bóveda'
        Invoke-Button 'Crear bóveda'
        Wait-Text 'Crear la bóveda'
        Assert-Visible 'Frase maestra', 'Repetir la frase maestra', 'Ver la frase maestra', 'Ver la repetición', 'Crear', 'Volver'
        Assert-Tooltip 'Ver la frase maestra'
        Assert-Tooltip 'Ver la repetición'
        Set-Field 'Frase maestra' $PhraseA
        Set-Field 'Repetir la frase maestra' $PhraseA
        Invoke-Button 'Crear'
        Wait-Text 'Antes de crear la bóveda'
        Assert-Visible 'Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.', 'Aceptar', 'Cancelar'
        Assert-That 'antes de aceptar no hay bóveda' (-not (Test-Path $VaultCopy))
        Invoke-Button 'Aceptar'
        Wait-Text 'Creando la bóveda…'
        Wait-Text $EmptyList 30
        Assert-Visible 'Credenciales'
        Assert-That 'la bóveda quedó en la carpeta del recorrido' (Test-Path $VaultCopy)
        Close-App $CreationMoment
    }

    Test-CaseWithVault 'US-001 QA-05' 'Encontrar la bóveda cerrada al volver' {
        Open-Vault
        Close-App
        Start-App 'Abrir la bóveda'
        Assert-Hidden 'Crear bóveda', 'Credenciales', $EmptyList
        Close-App
    }

    Test-CaseWithVault 'US-001 QA-06' 'No bloquear al pasar a otra ventana' {
        Open-Vault
        $window = $App.MainWindowHandle
        $null = [NativeWindow]::ShowWindow($window, 6)
        Wait-Until 'la ventana se minimiza' { [NativeWindow]::IsIconic($window) }
        $null = [NativeWindow]::ShowWindow($window, 9)
        Wait-Text $EmptyList
        $other = [Windows.Forms.Form]@{ Text = 'Otra ventana del recorrido' }
        try {
            $other.Show()
            Wait-Until 'otra ventana pasa al frente' {
                $other.Activate()
                $null = [NativeWindow]::SetForegroundWindow($other.Handle)
                [Windows.Forms.Application]::DoEvents()
                [NativeWindow]::GetForegroundWindow() -eq $other.Handle
            }
            $null = [NativeWindow]::SetForegroundWindow($window)
            Wait-Until 'la aplicación vuelve al frente' { Test-IsInFront }
        }
        finally { $other.Dispose() }
        Assert-Visible 'Credenciales', $EmptyList
        Close-App
    }

    Test-CaseWithVault 'US-001 QA-07' 'Abrir sin conexión' {
        Start-App 'Abrir la bóveda'
        Set-Field 'Frase maestra' $PhraseA
        $button = Find-Element $ControlType::Button 'Abrir'
        $press = $button.GetCurrentPattern([System.Windows.Automation.InvokePattern]::Pattern)
        $press.Invoke()
        Wait-Text 'Comprobando la frase maestra…' 5
        Assert-That 'mientras trabaja, el botón no está activo' (-not $button.Current.IsEnabled)
        $isRejected = $false
        try { $press.Invoke() } catch [System.Windows.Automation.ElementNotEnabledException] { $isRejected = $true }
        Assert-That 'no admite otra pulsación' $isRejected
        Wait-Text $EmptyList
        Close-App
        Assert-That 'no usó la red' (-not $NetworkUse[-1].Libraries -and $NetworkUse[-1].Connections -eq 0)
        $isOnline = @(Get-NetConnectionProfile -ErrorAction Ignore | Where-Object {
                'Internet' -in "$($_.IPv4Connectivity)", "$($_.IPv6Connectivity)" }).Count -gt 0
        if ($isOnline) { 'abre sin usar la red; el equipo tenía internet' } else { 'el equipo no tenía internet' }
    }

    Test-CaseWithVault 'US-001 QA-13' 'Usar una sola ventana' {
        Start-App 'Abrir la bóveda'
        $window = $App.MainWindowHandle
        $null = [NativeWindow]::ShowWindow($window, 6)
        Wait-Until 'la ventana se minimiza' { [NativeWindow]::IsIconic($window) }
        $second = New-AppProcess
        Assert-That 'la segunda ejecución termina sola' $second.WaitForExit(10000)
        Assert-That 'la segunda termina sin error' ($second.ExitCode -eq 0)
        Wait-Until 'la primera vuelve y queda al frente' { -not [NativeWindow]::IsIconic($window) -and (Test-IsInFront) }
        Close-App
    }

    Test-CaseWithVault 'US-001 QA-16' 'No dejar nada legible' {
        Start-App 'Abrir la bóveda'
        Set-Field 'Frase maestra' $PhraseB
        Invoke-Button 'Abrir'
        Wait-Text $Incorrect
        Set-Field 'Frase maestra' $PhraseA
        Invoke-Button 'Abrir'
        Wait-Text $EmptyList
        Close-App
        $folders = $DataFolder, $TempFolder
        # If the search did not find what is there, not finding the phrases would prove nothing.
        Assert-That 'la búsqueda encuentra lo que sí es legible' ((Find-Word 'WLPVAULT' $folders) -and (Find-Word 'accessState' $folders))
        $found = @($PhraseA, $PhraseB, 'changes', 'CREATE', 'padding' | ForEach-Object { Find-Word $_ $folders })
        Assert-That "no aparece $($found -join ', ')" ($found.Count -eq 0)
        "$(@(Get-ChildItem $folders -Recurse -File -Force).Count) archivos revisados, con los temporales"
    }

    Test-CaseWithVault 'US-001 QA-15' 'No abrir ni tocar una copia alterada' {
        $deviceData = Join-Path $DataFolder 'device.json'
        $savedCopy = [IO.File]::ReadAllBytes($VaultCopy)
        $savedData = [IO.File]::ReadAllBytes($deviceData)
        $copy = $savedCopy.Clone()
        $middle = [int]($copy.Length / 2)
        $copy[$middle] = $copy[$middle] -bxor 1
        try {
            [IO.File]::WriteAllBytes($VaultCopy, $copy)
            $before = (Get-FileHash $VaultCopy).Hash
            Start-App 'Abrir la bóveda'
            Set-Field 'Frase maestra' $PhraseA
            Invoke-Button 'Abrir'
            Wait-Text $Tampered
            Assert-Hidden 'Frase maestra', 'Abrir', 'Crear bóveda', 'Credenciales'
            Close-App
            Start-App $Tampered
            Assert-Hidden 'Frase maestra', 'Abrir', 'Crear bóveda', 'Credenciales'
            Close-App
            Assert-That 'la copia queda igual byte por byte' ((Get-FileHash $VaultCopy).Hash -eq $before)
        }
        finally {
            # The cases that follow open the vault.
            [IO.File]::WriteAllBytes($VaultCopy, $savedCopy)
            [IO.File]::WriteAllBytes($deviceData, $savedData)
        }
    }

    Test-CaseWithVault 'US-001 QA-20' 'Abrir las copias de las otras aplicaciones' {
        $savedCopy = [IO.File]::ReadAllBytes($VaultCopy)
        try {
            foreach ($origin in 'android', 'web') {
                $shared = Join-Path $RepositoryRoot "shared-test-cases/vault-file/created-by-$origin/vault.wlp"
                Copy-Item $shared $VaultCopy
                Start-App 'Abrir la bóveda'
                Set-Field 'Frase maestra' $PhraseB
                Invoke-Button 'Abrir'
                Wait-Text $Incorrect
                Set-Field 'Frase maestra' $PhraseA
                Invoke-Button 'Abrir'
                Wait-Text $EmptyList
                Close-App
                Assert-That "la copia de $origin queda igual" ((Get-FileHash $VaultCopy).Hash -eq (Get-FileHash $shared).Hash)
            }
        }
        # The cases that follow open the vault.
        finally { [IO.File]::WriteAllBytes($VaultCopy, $savedCopy) }
        'las de Android y la web'
    }

    Test-CaseWithVault 'US-001 QA-18' 'No comunicarse con nadie' {
        Open-Vault
        Close-App
        Assert-That 'se observaron la creación y la apertura' ($CreationMoment -in $NetworkUse.Moment)
        $used = @($NetworkUse | Where-Object { $_.Libraries -or $_.Connections })
        Assert-That "sin red: $(@($used | ForEach-Object { $_.Libraries } | Select-Object -Unique) -join ', ')" ($used.Count -eq 0)
        # Shows that the sign is real: this same script loads the library as soon as it opens a socket.
        $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
        $listener.Start()
        $listener.Stop()
        Assert-That 'la señal detecta a un programa que sí usa la red' ('mswsock.dll' -in (Get-Process -Id $PID).Modules.ModuleName)
        "$($NetworkUse.Count) ejecuciones, ninguna cargó las bibliotecas de red"
    }
}

Set-CaseSelection $PSBoundParameters
Start-Report 'windows-recorrer'
if (-not (Confirm-CaseSelection (Get-CaseNames { Invoke-Walk }))) { exit (Complete-Report $watch.Elapsed.TotalSeconds) }
# A normal walk takes about a minute. The limit also covers the build, which has its own.
[WalkLimit]::Start(300)
$real = Get-FolderState 'WhiteLightPass'
$development = Get-FolderState 'WhiteLightPass Debug'
New-Item -ItemType Directory $TempFolder | Out-Null
try {
    $AppProgram = Get-DebugProgram
    if ($AppProgram) {
        Invoke-Walk
    }
}
finally {
    [WalkLimit]::Stop()
    [WalkLimit]::KillAll()
    # Both names carry the suffix of this run, so nothing else can be in them.
    Remove-Item $DataFolder, $TempFolder -Recurse -Force -ErrorAction Ignore
}

$isUntouched = $real -eq (Get-FolderState 'WhiteLightPass') -and $development -eq (Get-FolderState 'WhiteLightPass Debug')
if ($isUntouched) { Add-Check 'OK' 'Tus bóvedas' 'la real y la de Visual Studio no cambiaron' }
else { Add-Check 'FALLA' 'Tus bóvedas' 'cambió una durante el recorrido; si tenías la aplicación abierta, puede ser por eso' }

exit (Complete-Report $watch.Elapsed.TotalSeconds)
