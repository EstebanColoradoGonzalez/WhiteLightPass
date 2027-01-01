namespace WhiteLightPassDesktop.Core.Screens;

using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using WhiteLightPassDesktop.Core.Device;

/// <summary>Chooses the screen from the status of the device (INT-01).</summary>
public sealed partial class MainViewModel : ObservableObject
{
    private readonly Device _device;

    public MainViewModel(Device device)
    {
        _device = device;
        CurrentScreen = ScreenForStatus();
    }

    [ObservableProperty]
    public partial Screen CurrentScreen { get; private set; }

    /// <summary>Asks the status again and shows its screen. Also how the creation goes back.</summary>
    public void Refresh() => CurrentScreen = ScreenForStatus();

    // RES-02: a vault can only be created in a device without one.
    [RelayCommand]
    private void ShowCreateVault()
    {
        if (_device.GetStatus().AccessState == AccessState.NoVault)
        {
            CurrentScreen = Screen.CreateVault;
        }
    }

    private Screen ScreenForStatus() => _device.GetStatus().AccessState switch
    {
        AccessState.NoVault => Screen.Welcome,
        AccessState.Open => Screen.CredentialList,
        _ => Screen.UnlockVault,
    };
}
