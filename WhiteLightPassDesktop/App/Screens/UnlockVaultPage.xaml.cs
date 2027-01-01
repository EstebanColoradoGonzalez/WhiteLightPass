namespace WhiteLightPassDesktop.App.Screens;

using System.ComponentModel;
using Microsoft.UI.Xaml.Controls;
using WhiteLightPassDesktop.Core.Screens;

public sealed partial class UnlockVaultPage : Page
{
    public UnlockVaultPage(UnlockVaultViewModel viewModel)
    {
        ViewModel = viewModel;
        InitializeComponent();
        ViewModel.PropertyChanged += OnViewModelChanged;
        Loaded += (_, _) => PassphraseInput.FocusBox();
    }

    public UnlockVaultViewModel ViewModel { get; }

    // After an incorrect passphrase, the field is ready to write. It has to be enabled again first.
    private void OnViewModelChanged(object? sender, PropertyChangedEventArgs e)
    {
        if (e.PropertyName == nameof(ViewModel.IsWorking) && !ViewModel.IsWorking)
        {
            DispatcherQueue.TryEnqueue(PassphraseInput.FocusBox);
        }
    }
}
