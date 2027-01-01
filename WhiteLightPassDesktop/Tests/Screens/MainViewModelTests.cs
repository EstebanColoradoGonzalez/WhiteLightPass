namespace WhiteLightPassDesktop.Tests.Screens;

using System.Threading.Tasks;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Device;
using WhiteLightPassDesktop.Core.Screens;
using WhiteLightPassDesktop.Tests.Access;
using WhiteLightPassDesktop.Tests.Storage;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

public class MainViewModelTests
{
    private readonly InMemoryDeviceStorage _storage = new();

    // US-001 QA-01
    [Fact]
    public void Given_a_device_without_a_vault_When_starting_Then_the_welcome_leads_to_the_creation()
    {
        // Given
        using var access = new Access(_storage, new FakeClock());
        var main = new MainViewModel(new Device(access, _storage));
        Screen first = main.CurrentScreen;

        // When
        main.ShowCreateVaultCommand.Execute(null);

        // Then
        Assert.Equal(Screen.Welcome, first);
        Assert.Equal(Screen.CreateVault, main.CurrentScreen);
    }

    // US-001 QA-05
    [Fact]
    public void Given_a_device_with_a_vault_When_starting_Then_it_asks_to_unlock_and_does_not_lead_to_the_creation()
    {
        // Given
        _storage.VaultCopy = TestVault.Copy();
        using var access = new Access(_storage, new FakeClock());
        var main = new MainViewModel(new Device(access, _storage));
        Screen first = main.CurrentScreen;

        // When
        main.ShowCreateVaultCommand.Execute(null);

        // Then
        Assert.Equal(Screen.UnlockVault, first);
        Assert.Equal(Screen.UnlockVault, main.CurrentScreen);
    }

    [Fact]
    public async Task Given_an_open_vault_When_it_locks_Then_the_list_is_no_longer_shown()
    {
        // Given
        using var access = new Access(_storage, new FakeClock());
        var main = new MainViewModel(new Device(access, _storage));
        await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);
        main.Refresh();
        Screen open = main.CurrentScreen;

        // When
        await access.LockAsync();
        main.Refresh();

        // Then
        Assert.Equal(Screen.CredentialList, open);
        Assert.Equal(Screen.UnlockVault, main.CurrentScreen);
    }
}
