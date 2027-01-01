namespace WhiteLightPassDesktop.App.Screens;

using Microsoft.UI.Xaml.Controls;
using WhiteLightPassDesktop.Core.Screens;

public sealed partial class WelcomePage : Page
{
    public WelcomePage(MainViewModel main)
    {
        Main = main;
        InitializeComponent();
    }

    public MainViewModel Main { get; }
}
