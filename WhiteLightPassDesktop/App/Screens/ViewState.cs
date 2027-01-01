namespace WhiteLightPassDesktop.App.Screens;

using Microsoft.UI.Xaml;

/// <summary>Turns the state of a ViewModel into what the controls understand.</summary>
public static class ViewState
{
    public static bool IsIdle(bool isWorking) => !isWorking;

    public static Visibility VisibleIfText(string text) => VisibleIfNot(text.Length == 0);

    public static Visibility VisibleIfNot(bool isHidden) => isHidden ? Visibility.Collapsed : Visibility.Visible;
}
