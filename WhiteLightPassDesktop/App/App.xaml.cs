namespace WhiteLightPassDesktop.App;

using System;
using Microsoft.UI.Xaml;
using WhiteLightPassDesktop.App.Composition;

public partial class App : Application
{
    // A longer wait would keep the process alive, and a new window would be handed to one that is ending.
    private static readonly TimeSpan _lockLimit = TimeSpan.FromMilliseconds(500);

    private MainWindow? _window;

    public App()
    {
        InitializeComponent();
    }

    /// <summary>CA-10: another start of the application brings this window to the front.</summary>
    public void BringToFront() => _window?.DispatcherQueue.TryEnqueue(_window.BringToFront);

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        var composition = new AppComposition();
        _window = new MainWindow();
        composition.ShowScreensIn(_window.ScreenFrame);
        _window.Closed += (_, _) => End(composition);
        _window.Activate();
    }

    // CA-04: closing the window locks the vault and ends the process. If a key is still being calculated,
    // ending the process forgets it all the same, and the save is whole or nothing (RNF-10).
    private static void End(AppComposition composition)
    {
        composition.Lock(_lockLimit);
        Environment.Exit(0);
    }
}
