namespace WhiteLightPassDesktop.App.Navigation;

using System;
using System.ComponentModel;
using Microsoft.UI.Xaml.Controls;
using WhiteLightPassDesktop.Core.Screens;

/// <summary>Shows in the frame the screen that <see cref="MainViewModel"/> says.</summary>
/// <remarks>It sets the content directly, so the frame keeps no history of screens to clear when locking.</remarks>
public sealed class Navigator
{
    private readonly Frame _frame;
    private readonly MainViewModel _main;
    private readonly Func<Screen, Page> _newPage;

    public Navigator(Frame frame, MainViewModel main, Func<Screen, Page> newPage)
    {
        _frame = frame;
        _main = main;
        _newPage = newPage;
        _main.PropertyChanged += OnMainChanged;
        Show();
    }

    private void OnMainChanged(object? sender, PropertyChangedEventArgs e)
    {
        if (e.PropertyName == nameof(MainViewModel.CurrentScreen))
        {
            Show();
        }
    }

    private void Show() => _frame.Content = _newPage(_main.CurrentScreen);
}
