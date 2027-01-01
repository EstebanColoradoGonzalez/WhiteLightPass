namespace WhiteLightPassDesktop.App.Screens;

using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

/// <summary>A hidden passphrase, with a button to see it and the reason why it is not valid.</summary>
public sealed partial class PassphraseField : UserControl
{
    public static readonly DependencyProperty PassphraseProperty = DependencyProperty.Register(
        nameof(Passphrase),
        typeof(string),
        typeof(PassphraseField),
        new PropertyMetadata(string.Empty, (field, _) => ((PassphraseField)field).ShowPassphrase()));

    public static readonly DependencyProperty ErrorProperty = DependencyProperty.Register(
        nameof(Error),
        typeof(string),
        typeof(PassphraseField),
        new PropertyMetadata(string.Empty, (field, _) => ((PassphraseField)field).ShowError()));

    private const string SeeGlyph = "\uE7B3";
    private const string HideGlyph = "\uED1A";

    public PassphraseField()
    {
        InitializeComponent();
        Loaded += (_, _) => ShowRevealButton();
    }

    public string Passphrase
    {
        get => (string)GetValue(PassphraseProperty);
        set => SetValue(PassphraseProperty, value);
    }

    public string Error
    {
        get => (string)GetValue(ErrorProperty);
        set => SetValue(ErrorProperty, value);
    }

    public string Header { get; set; } = string.Empty;

    /// <summary>What the button does while the passphrase is hidden.</summary>
    public string SeeText { get; set; } = string.Empty;

    /// <summary>What the button does while the passphrase is visible.</summary>
    public string HideText { get; set; } = string.Empty;

    private bool IsRevealed => Box.PasswordRevealMode == PasswordRevealMode.Visible;

    public void FocusBox() => Box.Focus(FocusState.Programmatic);

    private void OnPasswordChanged(object sender, RoutedEventArgs e) => Passphrase = Box.Password;

    private void OnRevealClick(object sender, RoutedEventArgs e)
    {
        Box.PasswordRevealMode = IsRevealed ? PasswordRevealMode.Hidden : PasswordRevealMode.Visible;
        ShowRevealButton();
    }

    private void ShowPassphrase()
    {
        if (Box.Password != Passphrase)
        {
            Box.Password = Passphrase;
        }
    }

    private void ShowError()
    {
        ErrorText.Text = Error;
        ErrorText.Visibility = Error.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
    }

    private void ShowRevealButton()
    {
        string text = IsRevealed ? HideText : SeeText;
        RevealIcon.Glyph = IsRevealed ? HideGlyph : SeeGlyph;
        AutomationProperties.SetName(RevealButton, text);
        ToolTipService.SetToolTip(RevealButton, text);
    }
}
