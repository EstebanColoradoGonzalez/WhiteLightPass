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

public sealed class UnlockVaultViewModelTests : IDisposable
{
    private const string TamperedMessage =
        "La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.";

    private readonly InMemoryDeviceStorage _storage = new() { VaultCopy = TestVault.Copy() };
    private readonly Access _access;
    private readonly MainViewModel _main;
    private readonly UnlockVaultViewModel _screen;

    public UnlockVaultViewModelTests() => (_access, _main, _screen) = Start();

    public void Dispose() => _access.Dispose();

    // US-001 QA-07
    [Fact]
    public async Task Given_the_right_passphrase_When_unlocking_Then_it_works_once_and_shows_the_list()
    {
        // Given
        _screen.Passphrase = TestVault.PassphraseA;
        int timesWorking = 0;
        _screen.PropertyChanged += (_, change) =>
            timesWorking += change.PropertyName == nameof(_screen.IsWorking) && _screen.IsWorking ? 1 : 0;

        // When
        Task first = _screen.UnlockCommand.ExecuteAsync(null);
        bool isWorking = _screen.IsWorking;
        await _screen.UnlockCommand.ExecuteAsync(null);
        await first;

        // Then
        Assert.True(isWorking);
        Assert.Equal(1, timesWorking);
        Assert.False(_screen.IsWorking);
        Assert.Empty(_screen.Passphrase);
        Assert.Equal(Screen.CredentialList, _main.CurrentScreen);
    }

    // US-001 QA-08
    [Theory]
    [InlineData("Siete faros miran al norte")]
    [InlineData("canción verde bajo la lluvia 27")]
    [InlineData("Cancion verde bajo la lluvia 27")]
    [InlineData("Canción verde bajo la lluvia 27 ")]
    [InlineData("Canción verde bajo la lluvia 2")]
    public async Task Given_an_incorrect_passphrase_When_unlocking_Then_it_says_so_and_the_field_is_ready(
        string passphrase)
    {
        // Given
        _screen.Passphrase = passphrase;

        // When
        await _screen.UnlockCommand.ExecuteAsync(null);

        // Then
        Assert.Equal("La frase maestra no es correcta. Vuelve a intentarlo.", _screen.ErrorMessage);
        Assert.Empty(_screen.Passphrase);
        Assert.Empty(_screen.PassphraseError);
        Assert.False(_screen.IsCopyTampered);
        Assert.Equal(Screen.UnlockVault, _main.CurrentScreen);
    }

    // US-001 QA-08
    [Fact]
    public async Task Given_an_empty_field_after_an_error_When_unlocking_Then_it_asks_for_the_passphrase()
    {
        // Given
        _screen.Passphrase = TestVault.PassphraseB;
        await _screen.UnlockCommand.ExecuteAsync(null);

        // When
        await _screen.UnlockCommand.ExecuteAsync(null);

        // Then
        Assert.Equal("Falta la frase maestra", _screen.PassphraseError);
        Assert.Empty(_screen.ErrorMessage);
    }

    // US-001 QA-15
    [Fact]
    public async Task Given_a_tampered_copy_When_unlocking_Then_it_says_so_and_asks_for_nothing_also_after_a_restart()
    {
        // Given
        _storage.VaultCopy![500_000] ^= 1;
        _screen.Passphrase = TestVault.PassphraseA;
        bool askedBefore = !_screen.IsCopyTampered;

        // When
        await _screen.UnlockCommand.ExecuteAsync(null);

        // Then
        Assert.True(askedBefore);
        Assert.Equal(TamperedMessage, _screen.ErrorMessage);
        Assert.True(_screen.IsCopyTampered);
        (Access access, MainViewModel main, UnlockVaultViewModel screen) = Start();
        using (access)
        {
            Assert.Equal(Screen.UnlockVault, main.CurrentScreen);
            Assert.True(screen.IsCopyTampered);
            Assert.Equal(TamperedMessage, screen.ErrorMessage);
        }
    }

    [Fact]
    public async Task Given_a_device_that_does_not_let_read_When_unlocking_Then_the_message_has_its_detail()
    {
        // Given
        _storage.FailsToRead = true;
        _screen.Passphrase = TestVault.PassphraseA;

        // When
        await _screen.UnlockCommand.ExecuteAsync(null);

        // Then
        Assert.Equal(
            "Esta acción no se puede hacer ahora. El dispositivo no dejó leer la copia de la bóveda. Vuelve a intentarlo.",
            _screen.ErrorMessage);
        Assert.False(_screen.IsCopyTampered);
    }

    [Fact]
    public async Task Given_a_copy_of_a_newer_version_When_unlocking_Then_it_asks_to_update()
    {
        // Given
        _storage.VaultCopy = TestVault.Alter(_storage.VaultCopy!, position: 8, [0, 2], recalculateChecksum: true);
        _screen.Passphrase = TestVault.PassphraseA;

        // When
        await _screen.UnlockCommand.ExecuteAsync(null);

        // Then
        Assert.Equal(
            "Esta acción no se puede hacer ahora. Esta copia de la bóveda necesita una versión más nueva de WhiteLightPass. Actualízalo para abrirla.",
            _screen.ErrorMessage);
    }

    private (Access Access, MainViewModel Main, UnlockVaultViewModel Screen) Start()
    {
        var access = new Access(_storage, new FakeClock());
        var device = new Device(access, _storage);
        var main = new MainViewModel(device);
        return (access, main, new UnlockVaultViewModel(access, device, main));
    }
}
