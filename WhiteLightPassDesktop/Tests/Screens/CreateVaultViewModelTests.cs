namespace WhiteLightPassDesktop.Tests.Screens;

using System;
using System.Threading.Tasks;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Device;
using WhiteLightPassDesktop.Core.Screens;
using WhiteLightPassDesktop.Tests.Access;
using WhiteLightPassDesktop.Tests.Storage;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

public sealed class CreateVaultViewModelTests : IDisposable
{
    private readonly InMemoryDeviceStorage _storage = new();
    private readonly Access _access;
    private readonly MainViewModel _main;
    private readonly CreateVaultViewModel _screen;

    public CreateVaultViewModelTests()
    {
        _access = new Access(_storage, new FakeClock());
        _main = new MainViewModel(new Device(_access, _storage));
        _main.ShowCreateVaultCommand.Execute(null);
        _screen = new CreateVaultViewModel(_access, _main);
    }

    public void Dispose() => _access.Dispose();

    // US-001 QA-01
    [Fact]
    public async Task Given_two_equal_passphrases_When_accepting_the_warnings_Then_the_list_is_shown()
    {
        // Given
        Write(TestVault.PassphraseA, TestVault.PassphraseA);

        // When
        await _screen.CreateCommand.ExecuteAsync(null);
        string warning = Assert.Single(_screen.Warnings);
        Screen whileAsking = _main.CurrentScreen;
        await _screen.AcceptWarningsCommand.ExecuteAsync(null);

        // Then
        Assert.Equal(
            "Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla.", warning);
        Assert.Equal(Screen.CreateVault, whileAsking);
        Assert.Equal(Screen.CredentialList, _main.CurrentScreen);
        Assert.NotNull(_storage.VaultCopy);
        Assert.Empty(_screen.Warnings);
        Assert.Empty(_screen.Passphrase);
        Assert.Empty(_screen.Repetition);
    }

    // US-001 QA-02
    [Fact]
    public async Task Given_the_warnings_When_cancelling_them_Then_it_stays_in_the_creation_without_a_vault()
    {
        // Given
        Write(TestVault.PassphraseA, TestVault.PassphraseA);
        await _screen.CreateCommand.ExecuteAsync(null);

        // When
        _screen.CancelWarningsCommand.Execute(null);

        // Then
        Assert.Empty(_screen.Warnings);
        Assert.Equal(Screen.CreateVault, _main.CurrentScreen);
        Assert.Null(_storage.VaultCopy);
    }

    // US-001 QA-03
    [Theory]
    [InlineData("", "", "Falta la frase maestra", "")]
    [InlineData("", "Siete faros miran al norte", "Falta la frase maestra", "")]
    [InlineData("Siete faros miran al norte", "", "", "No coinciden")]
    [InlineData("Siete faros miran al norte", "Siete faros miran al nrote", "", "No coinciden")]
    [InlineData("Siete faros miran al norte", "siete faros miran al norte", "", "No coinciden")]
    [InlineData("Siete faros miran al norte", "Siete faros miran al norte ", "", "No coinciden")]
    public async Task Given_an_empty_or_different_passphrase_When_creating_Then_the_reason_is_next_to_the_field(
        string passphrase, string repetition, string passphraseError, string repetitionError)
    {
        // Given
        Write(passphrase, repetition);

        // When
        await _screen.CreateCommand.ExecuteAsync(null);

        // Then
        Assert.Equal(passphraseError, _screen.PassphraseError);
        Assert.Equal(repetitionError, _screen.RepetitionError);
        Assert.Empty(_screen.ErrorMessage);
        Assert.Empty(_screen.Warnings);
        Assert.Null(_storage.VaultCopy);
    }

    [Fact]
    public async Task Given_a_reason_next_to_a_field_When_writing_in_it_Then_it_goes_away()
    {
        // Given
        await _screen.CreateCommand.ExecuteAsync(null);
        string passphraseError = _screen.PassphraseError;
        _screen.Passphrase = "a";
        await _screen.CreateCommand.ExecuteAsync(null);
        string repetitionError = _screen.RepetitionError;

        // When
        _screen.Repetition = "a";

        // Then
        Assert.NotEmpty(passphraseError);
        Assert.NotEmpty(repetitionError);
        Assert.Empty(_screen.PassphraseError);
        Assert.Empty(_screen.RepetitionError);
    }

    // US-001 QA-12
    [Fact]
    public async Task Given_a_device_that_cannot_save_When_creating_Then_it_says_so_and_can_be_retried()
    {
        // Given
        _storage.FailsToSaveCopy = true;
        Write(TestVault.PassphraseA, TestVault.PassphraseA);
        await _screen.AcceptWarningsCommand.ExecuteAsync(null);
        string message = _screen.ErrorMessage;
        Screen afterFailure = _main.CurrentScreen;

        // When
        _storage.FailsToSaveCopy = false;
        await _screen.CreateCommand.ExecuteAsync(null);
        string messageAfterRetrying = _screen.ErrorMessage;
        await _screen.AcceptWarningsCommand.ExecuteAsync(null);

        // Then
        Assert.Equal(
            "La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.",
            message);
        Assert.Equal(Screen.CreateVault, afterFailure);
        Assert.Empty(messageAfterRetrying);
        Assert.Equal(Screen.CredentialList, _main.CurrentScreen);
    }

    [Fact]
    public async Task Given_a_vault_made_meanwhile_When_creating_another_Then_it_says_that_there_is_one()
    {
        // Given
        await _access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);
        Write(TestVault.PassphraseB, TestVault.PassphraseB);

        // When
        await _screen.CreateCommand.ExecuteAsync(null);

        // Then
        Assert.Equal("Ya hay una bóveda en este dispositivo.", _screen.ErrorMessage);
    }

    [Fact]
    public async Task Given_a_creation_in_progress_When_pressing_again_Then_the_second_press_does_nothing()
    {
        // Given
        Write(TestVault.PassphraseA, TestVault.PassphraseA);
        Task first = _screen.AcceptWarningsCommand.ExecuteAsync(null);
        bool isWorking = _screen.IsWorking;

        // When
        await _screen.CreateCommand.ExecuteAsync(null);
        _screen.GoBackCommand.Execute(null);
        Screen whileWorking = _main.CurrentScreen;
        await first;

        // Then
        Assert.True(isWorking);
        Assert.Equal(Screen.CreateVault, whileWorking);
        Assert.False(_screen.IsWorking);
        Assert.Equal(1, _storage.CopyWriteCount);
        Assert.Empty(_screen.ErrorMessage);
    }

    [Fact]
    public void Given_the_creation_When_going_back_Then_the_welcome_is_shown()
    {
        // Given, When
        _screen.GoBackCommand.Execute(null);

        // Then
        Assert.Equal(Screen.Welcome, _main.CurrentScreen);
    }

    private void Write(string passphrase, string repetition)
    {
        _screen.Passphrase = passphrase;
        _screen.Repetition = repetition;
    }
}
