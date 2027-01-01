namespace WhiteLightPassDesktop.App.Composition;

using System;
using System.IO;
using Microsoft.UI.Xaml.Controls;
using WhiteLightPassDesktop.App.Navigation;
using WhiteLightPassDesktop.App.Screens;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Device;
using WhiteLightPassDesktop.Core.Screens;
using WhiteLightPassDesktop.Core.Storage;

/// <summary>Creates the components and connects them. The only place that knows them all.</summary>
public sealed class AppComposition : IDisposable
{
    private readonly Access _access;
    private readonly Device _device;
    private readonly MainViewModel _main;

    public AppComposition()
    {
        string localData = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
        var storage = new FileDeviceStorage(Path.Combine(localData, AppIdentity.Name));
        _access = new Access(storage, TimeProvider.System);
        _device = new Device(_access, storage);
        _main = new MainViewModel(_device);
    }

    /// <summary>Shows in the frame the screen that corresponds, now and each time it changes.</summary>
    public void ShowScreensIn(Frame frame) => _ = new Navigator(frame, _main, NewPage);

    /// <summary>Locks the vault, if it is open. A save in progress delays it.</summary>
    /// <returns>False if it did not finish in time.</returns>
    public bool Lock(TimeSpan limit) => _access.LockAsync().Wait(limit);

    public void Dispose() => _access.Dispose();

    private Page NewPage(Screen screen) => screen switch
    {
        Screen.Welcome => new WelcomePage(_main),
        Screen.CreateVault => new CreateVaultPage(new CreateVaultViewModel(_access, _main)),
        Screen.UnlockVault => new UnlockVaultPage(new UnlockVaultViewModel(_access, _device, _main)),
        Screen.CredentialList => new CredentialListPage(),
        _ => throw new ArgumentOutOfRangeException(nameof(screen)),
    };
}
