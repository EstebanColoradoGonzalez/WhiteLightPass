namespace WhiteLightPassDesktop.App;

using System.Runtime.InteropServices;

/// <summary>What Windows offers to change which window is in front. WinUI has no equivalent.</summary>
internal static partial class NativeWindow
{
    [LibraryImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    [DefaultDllImportSearchPaths(DllImportSearchPath.System32)]
    public static partial bool SetForegroundWindow(nint window);

    [LibraryImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    [DefaultDllImportSearchPaths(DllImportSearchPath.System32)]
    public static partial bool AllowSetForegroundWindow(uint processId);
}
