namespace WhiteLightPassDesktop.Core.Screens;

using System.Collections.Generic;
using System.Threading.Tasks;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using WhiteLightPassDesktop.Core.Access;

public sealed partial class CreateVaultViewModel(Access access, MainViewModel main) : ObservableObject
{
    private const string RepetitionIsDifferent = "No coinciden";

    [ObservableProperty]
    public partial string Passphrase { get; set; } = string.Empty;

    [ObservableProperty]
    public partial string Repetition { get; set; } = string.Empty;

    [ObservableProperty]
    public partial string PassphraseError { get; private set; } = string.Empty;

    [ObservableProperty]
    public partial string RepetitionError { get; private set; } = string.Empty;

    [ObservableProperty]
    public partial string ErrorMessage { get; private set; } = string.Empty;

    /// <summary>The warnings to accept before creating. The view shows them while there are any.</summary>
    [ObservableProperty]
    public partial IReadOnlyList<string> Warnings { get; private set; } = [];

    [ObservableProperty]
    public partial bool IsWorking { get; private set; }

    [RelayCommand]
    private Task CreateAsync() => CreateAsync(acceptsNoRecovery: false);

    [RelayCommand]
    private Task AcceptWarningsAsync()
    {
        Warnings = [];
        return CreateAsync(acceptsNoRecovery: true);
    }

    [RelayCommand]
    private void CancelWarnings() => Warnings = [];

    [RelayCommand]
    private void GoBack()
    {
        if (!IsWorking)
        {
            main.Refresh();
        }
    }

    private async Task CreateAsync(bool acceptsNoRecovery)
    {
        if (IsWorking)
        {
            return;
        }

        ErrorMessage = string.Empty;
        PassphraseError = string.Empty;
        RepetitionError = string.Empty;
        if (Passphrase.Length > 0 && Passphrase != Repetition)
        {
            RepetitionError = RepetitionIsDifferent;
            return;
        }

        IsWorking = true;
        Result<AccessState> result = await access.CreateAsync(Passphrase, acceptsNoRecovery);
        IsWorking = false;
        Show(result);
    }

    private void Show(Result<AccessState> result)
    {
        switch (result.Error)
        {
            case null:
                Passphrase = string.Empty;
                Repetition = string.Empty;
                main.Refresh();
                break;
            case { Code: ErrorCode.InvalidData } error:
                PassphraseError = string.Join(' ', error.Details);
                break;
            case { Code: ErrorCode.MissingConfirmation } error:
                Warnings = error.Details;
                break;
            default:
                ErrorMessage = result.Error.FullMessage;
                break;
        }
    }

    partial void OnPassphraseChanged(string value) => PassphraseError = string.Empty;

    partial void OnRepetitionChanged(string value) => RepetitionError = string.Empty;
}
