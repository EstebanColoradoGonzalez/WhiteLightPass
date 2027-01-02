# Handles the real window through UI Automation, the way a screen reader does.

Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes, System.Drawing, System.Windows.Forms
Add-Type -TypeDefinition @'
using System;
using System.Collections.Concurrent;
using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Threading;

public static class NativeWindow
{
    public struct Rect { public int Left, Top, Right, Bottom; }
    public struct Point { public int X, Y; }

    [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr window, IntPtr context, uint flags);
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr window, out Rect rect);
    [DllImport("user32.dll")] public static extern IntPtr SendMessageW(IntPtr window, uint message, IntPtr kind, IntPtr extra);
    [DllImport("user32.dll")] public static extern bool IsIconic(IntPtr window);
    [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr window, int command);
    [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
    [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr window);
    [DllImport("user32.dll")] public static extern bool SetCursorPos(int x, int y);
    [DllImport("user32.dll", EntryPoint = "mouse_event")] public static extern void MouseEvent(uint flags, int x, int y, uint data, UIntPtr extra);
    [DllImport("user32.dll")] public static extern bool GetCursorPos(out Point point);
    [DllImport("user32.dll")] public static extern IntPtr SetThreadDpiAwarenessContext(IntPtr context);
}

/// Ends the walk even if a call to a hung window never returns.
public static class WalkLimit
{
    private static readonly ConcurrentBag<Process> Started = new();
    private static Timer timer;

    public static void Watch(Process process) => Started.Add(process);

    public static void Start(int seconds) => timer = new Timer(_ =>
    {
        KillAll();
        Thread.Sleep(10000);
        Console.WriteLine("RESULTADO: EN ROJO. El recorrido se colgó y se detuvo.");
        Environment.Exit(2);
    }, null, seconds * 1000, Timeout.Infinite);

    public static void Stop() => timer?.Dispose();

    public static void KillAll()
    {
        foreach (var process in Started)
        {
            try { if (!process.HasExited) process.Kill(); } catch (InvalidOperationException) { }
        }
    }
}
'@

$script:Automation = [System.Windows.Automation.AutomationElement]
$script:ControlType = [System.Windows.Automation.ControlType]
$script:App = $null

# Waits for a condition, never for a fixed time. Only the gap between two looks is fixed.
function Wait-Until([string] $What, [scriptblock] $Condition, [int] $Seconds = 10) {
    $watch = [Diagnostics.Stopwatch]::StartNew()
    while ($watch.Elapsed.TotalSeconds -lt $Seconds) {
        try {
            if (& $Condition) { return }
        }
        catch [System.Windows.Automation.ElementNotAvailableException] {
            # The screen changed while it was being read: look again.
            Write-Log "  la pantalla cambió mientras se leía: $What"
        }
        [Threading.Thread]::Sleep(40)
    }
    throw "no ocurrió en $Seconds s: $What"
}

function Assert-That([string] $What, [bool] $IsTrue) {
    if (-not $IsTrue) { throw "no se cumple: $What" }
}

function New-AppProcess {
    $options = @{ FilePath = $AppProgram; PassThru = $true; Environment = $AppEnvironment }
    $process = Start-Process @options
    $null = $process.Handle
    [WalkLimit]::Watch($process)
    return $process
}

function Start-App([string] $FirstText) {
    $script:App = New-AppProcess
    Wait-Until 'aparece la ventana' { $App.Refresh(); $App.MainWindowHandle -ne 0 } 20
    Wait-Text $FirstText
}

# Closes the window as the user does, and checks that the process ends. The moment tells apart what the run was for.
function Close-App([string] $Moment = 'apertura') {
    Save-NetworkUse $Moment
    $null = $App.CloseMainWindow()
    Assert-That 'al cerrar la ventana, el proceso termina en 5 s' $App.WaitForExit(5000)
    Assert-That 'el proceso termina sin error' ($App.ExitCode -eq 0)
}

function Get-Elements {
    $window = $Automation::FromHandle($App.MainWindowHandle)
    return $window.FindAll('Descendants', [System.Windows.Automation.Condition]::TrueCondition)
}

function Find-Element($Type, [string] $Name) {
    foreach ($element in Get-Elements) {
        $current = $element.Current
        if ($current.ControlType -eq $Type -and $current.Name -ceq $Name -and -not $current.IsOffscreen) { return $element }
    }
}

function Get-VisibleNames {
    foreach ($element in Get-Elements) {
        $current = $element.Current
        $isRead = $current.ControlType -in $ControlType::Text, $ControlType::Button, $ControlType::Edit
        if ($isRead -and $current.Name -and -not $current.IsOffscreen) { $current.Name }
    }
}

function Wait-Text([string] $Text, [int] $Seconds = 15) {
    Wait-Until "se lee '$Text'" { Find-Element $ControlType::Text $Text } $Seconds
}

function Assert-Visible([string[]] $Names) {
    $visible = @(Get-VisibleNames)
    foreach ($name in $Names) { Assert-That "se ve '$name'" ($visible -ccontains $name) }
}

function Assert-Hidden([string[]] $Names) {
    $visible = @(Get-VisibleNames)
    foreach ($name in $Names) { Assert-That "no se ve '$name'" ($visible -cnotcontains $name) }
}

function Invoke-Button([string] $Name) {
    Wait-Until "se puede pulsar '$Name'" { ($button = Find-Element $ControlType::Button $Name) -and $button.Current.IsEnabled }
    (Find-Element $ControlType::Button $Name).GetCurrentPattern([System.Windows.Automation.InvokePattern]::Pattern).Invoke()
}

function Set-Field([string] $Name, [string] $Value) {
    Wait-Until "se puede escribir en '$Name'" { ($field = Find-Element $ControlType::Edit $Name) -and $field.Current.IsEnabled }
    (Find-Element $ControlType::Edit $Name).GetCurrentPattern([System.Windows.Automation.ValuePattern]::Pattern).SetValue($Value)
}

function Test-IsInFront { return [NativeWindow]::GetForegroundWindow() -eq $App.MainWindowHandle }

# Puts the pointer over a button, reads its help and returns the pointer to its place.
function Assert-Tooltip([string] $Name) {
    $null = [NativeWindow]::SetThreadDpiAwarenessContext([IntPtr]::new(-4))
    $before = [NativeWindow+Point]::new()
    $null = [NativeWindow]::GetCursorPos([ref] $before)
    $area = (Find-Element $ControlType::Button $Name).Current.BoundingRectangle
    $ownProcess = [System.Windows.Automation.PropertyCondition]::new($Automation::ProcessIdProperty, $App.Id)
    $isTooltip = [System.Windows.Automation.PropertyCondition]::new($Automation::ControlTypeProperty, $ControlType::ToolTip)
    try {
        $script:hover = $null
        Wait-Until "aparece la ayuda '$Name' al pasar el puntero" {
            # The help appears if the pointer comes in and stays still. Coming in again covers a real movement.
            if (-not $hover -or $hover.Elapsed.TotalSeconds -gt 3) {
                $null = [NativeWindow]::SetForegroundWindow($App.MainWindowHandle)
                $null = [NativeWindow]::SetCursorPos($area.X + $area.Width / 2, $area.Y - $area.Height)
                [Threading.Thread]::Sleep(40)
                $null = [NativeWindow]::SetCursorPos($area.X + $area.Width / 2, $area.Y + $area.Height / 2)
                # Placing the pointer is not enough for the window to notice it: it also has to move a little.
                foreach ($step in 1..4) {
                    [Threading.Thread]::Sleep(40)
                    [NativeWindow]::MouseEvent(1, 1, 0, 0, [UIntPtr]::Zero)
                }
                $script:hover = [Diagnostics.Stopwatch]::StartNew()
            }
            foreach ($window in $Automation::RootElement.FindAll('Children', $ownProcess)) {
                foreach ($tooltip in $window.FindAll('Subtree', $isTooltip)) {
                    if ($tooltip.Current.Name -ceq $Name) { return $true }
                }
            }
        } 15
    }
    finally {
        $null = [NativeWindow]::SetCursorPos($before.X, $before.Y)
    }
}

# Windows loads these libraries when a program uses the network, and they stay until it ends.
# So a connection is noticed even if nobody was looking at the moment it was open.
function Save-NetworkUse([string] $Moment) {
    $App.Refresh()
    $names = @($App.Modules.ModuleName)
    Assert-That 'se pudo leer qué bibliotecas usa el proceso' ($names.Count -gt 20)
    $network = @($names | Where-Object { $_ -in 'ws2_32.dll', 'mswsock.dll', 'winhttp.dll', 'wininet.dll', 'webio.dll', 'msquic.dll' })
    $connections = @(Get-NetTCPConnection -OwningProcess $App.Id -ErrorAction Ignore) +
        @(Get-NetUDPEndpoint -OwningProcess $App.Id -ErrorAction Ignore)
    $NetworkUse.Add([pscustomobject]@{ Moment = $Moment; Libraries = $network; Connections = $connections.Count })
}

function Save-Screenshot([string] $Name) {
    $App.Refresh()
    if ($App.HasExited -or $App.MainWindowHandle -eq 0) { return }
    $area = [NativeWindow+Rect]::new()
    $null = [NativeWindow]::GetWindowRect($App.MainWindowHandle, [ref] $area)
    $image = [Drawing.Bitmap]::new($area.Right - $area.Left, $area.Bottom - $area.Top)
    $graphics = [Drawing.Graphics]::FromImage($image)
    $context = $graphics.GetHdc()
    $null = [NativeWindow]::PrintWindow($App.MainWindowHandle, $context, 2)
    $graphics.ReleaseHdc($context)
    $image.Save((Join-Path $ReportFolder "$Name.png"))
    $graphics.Dispose()
    $image.Dispose()
}
