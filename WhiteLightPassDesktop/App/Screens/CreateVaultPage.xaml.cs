namespace WhiteLightPassDesktop.App.Screens;

using System;
using System.ComponentModel;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using WhiteLightPassDesktop.Core.Screens;

public sealed partial class CreateVaultPage : Page
{
    public CreateVaultPage(CreateVaultViewModel viewModel)
    {
        ViewModel = viewModel;
        InitializeComponent();
        ViewModel.PropertyChanged += OnViewModelChanged;
        Loaded += (_, _) => PassphraseInput.FocusBox();
    }

    public CreateVaultViewModel ViewModel { get; }

    private async void OnViewModelChanged(object? sender, PropertyChangedEventArgs e)
    {
        if (e.PropertyName != nameof(ViewModel.Warnings) || ViewModel.Warnings.Count == 0)
        {
            return;
        }

        ContentDialogResult answer = await NewWarningsDialog().ShowAsync();
        if (answer == ContentDialogResult.Primary)
        {
            ViewModel.AcceptWarningsCommand.Execute(null);
        }
        else
        {
            ViewModel.CancelWarningsCommand.Execute(null);
        }
    }

    private ContentDialog NewWarningsDialog()
    {
        var content = new StackPanel { Spacing = 12 };
        foreach (string warning in ViewModel.Warnings)
        {
            content.Children.Add(new TextBlock { Text = warning, TextWrapping = TextWrapping.Wrap });
        }

        return new ContentDialog
        {
            XamlRoot = XamlRoot,
            Title = "Antes de crear la bóveda",
            Content = content,
            PrimaryButtonText = "Aceptar",
            CloseButtonText = "Cancelar",
        };
    }
}
