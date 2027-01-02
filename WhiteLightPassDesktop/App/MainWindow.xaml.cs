namespace WhiteLightPassDesktop.App;

using System;
using Microsoft.UI.Windowing;
using Microsoft.UI.Xaml;
using WinRT.Interop;

public sealed partial class MainWindow : Window
{
    public MainWindow()
    {
        InitializeComponent();

        // The icon of the program is not the one of its window.
        AppWindow.SetIcon($@"{AppContext.BaseDirectory}Assets\AppIcon.ico");
    }

    /// <summary>Restores the window if it is minimized and puts it in front of the others.</summary>
    public void BringToFront()
    {
        if (AppWindow.Presenter is OverlappedPresenter { State: OverlappedPresenterState.Minimized } presenter)
        {
            presenter.Restore();
        }

        Activate();
        NativeWindow.SetForegroundWindow(WindowNative.GetWindowHandle(this));
    }
}
