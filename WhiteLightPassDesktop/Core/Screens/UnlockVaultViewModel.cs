namespace WhiteLightPassDesktop.Core.Screens;

using System.Threading.Tasks;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Device;

public sealed partial class UnlockVaultViewModel : ObservableObject
{
    private readonly Access _access;
    private readonly MainViewModel _main;

    public UnlockVaultViewModel(Access access, Device device, MainViewModel main)
    {
        _access = access;
        _main = main;
        IsCopyTampered = device.GetStatus().AccessState == AccessState.TamperedCopy;
        if (IsCopyTampered)
        {
            ErrorMessage = ErrorMessages.For(ErrorCode.TamperedCopy);
        }
    }

    [ObservableProperty]
    public partial string Passphrase { get; set; } = string.Empty;

    [ObservableProperty]
    public partial string PassphraseError { get; private set; } = string.Empty;

    [ObservableProperty]
    public partial string ErrorMessage { get; private set; } = string.Empty;

    [ObservableProperty]
    public partial bool IsWorking { get; private set; }

    /// <summary>The copy cannot be opened with any passphrase, so none is asked. US-014 replaces this.</summary>
    [ObservableProperty]
    public partial bool IsCopyTampered { get; private set; }

    [RelayCommand]
    private async Task UnlockAsync()
    {
        if (IsWorking || IsCopyTampered)
        {
            return;
        }

        ErrorMessage = string.Empty;
        PassphraseError = string.Empty;
        IsWorking = true;
        Result<AccessState> result = await _access.UnlockAsync(Passphrase);
        IsWorking = false;
        Show(result);
    }

    private void Show(Result<AccessState> result)
    {
        if (result.IsSuccess)
        {
            Passphrase = string.Empty;
            _main.Refresh();
            return;
        }

        if (result.Error.Code == ErrorCode.InvalidData)
        {
            PassphraseError = string.Join(' ', result.Error.Details);
            return;
        }

        if (result.Error.Code is ErrorCode.IncorrectUnlock or ErrorCode.TamperedCopy)
        {
            Passphrase = string.Empty;
        }

        IsCopyTampered = result.Error.Code == ErrorCode.TamperedCopy;
        ErrorMessage = result.Error.FullMessage;
    }

    partial void OnPassphraseChanged(string value) => PassphraseError = string.Empty;
}
