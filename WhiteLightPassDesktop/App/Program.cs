namespace WhiteLightPassDesktop.App;

using System;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;
using Microsoft.Windows.AppLifecycle;
using WhiteLightPassDesktop.App.Composition;
using WinRT;

/// <summary>Starts the application, or hands over to the one that is already open (CA-10).</summary>
public static class Program
{
    [STAThread]
    public static void Main()
    {
        ComWrappersSupport.InitializeComWrappers();
        var instance = AppInstance.FindOrRegisterForKey(AppIdentity.Name);
        if (!instance.IsCurrent)
        {
            HandOver(instance);
            return;
        }

        instance.Activated += (_, _) => (Application.Current as App)?.BringToFront();
        Application.Start(parameters =>
        {
            SynchronizationContext.SetSynchronizationContext(
                new DispatcherQueueSynchronizationContext(DispatcherQueue.GetForCurrentThread()));
            _ = new App();
        });
    }

    private static void HandOver(AppInstance instance)
    {
        // Windows only lets the program that the user just started choose which window is in front.
        NativeWindow.AllowSetForegroundWindow(instance.ProcessId);
        AppActivationArguments activation = AppInstance.GetCurrent().GetActivatedEventArgs();
        Task.Run(async () => await instance.RedirectActivationToAsync(activation)).Wait();
    }
}
