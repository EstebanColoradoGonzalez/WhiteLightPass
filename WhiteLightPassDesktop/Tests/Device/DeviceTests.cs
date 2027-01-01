namespace WhiteLightPassDesktop.Tests.Device;

using System;
using System.Threading.Tasks;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Device;
using WhiteLightPassDesktop.Core.Storage;
using WhiteLightPassDesktop.Tests.Access;
using WhiteLightPassDesktop.Tests.Storage;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

public class DeviceTests
{
    private readonly InMemoryDeviceStorage _storage = new();

    [Fact]
    public void Given_a_new_device_When_asking_its_status_Then_it_has_the_initial_data()
    {
        // Given
        using var access = new Access(_storage, new FakeClock());

        // When
        DeviceStatus status = new Device(access, _storage).GetStatus();

        // Then
        Assert.Equal(
            new DeviceStatus(
                AccessState.NoVault,
                ConnectionState.Disconnected,
                RequiresKeyFile: null,
                HasUnlockChanged: false,
                PendingChangeCount: 0,
                HasClipboardToClear: false),
            status);
    }

    // US-001 QA-05
    [Fact]
    public async Task Given_a_vault_When_it_opens_and_locks_Then_the_status_follows_it()
    {
        // Given
        using var access = new Access(_storage, new FakeClock());
        var device = new Device(access, _storage);

        // When
        await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);
        DeviceStatus open = device.GetStatus();
        await access.LockAsync();
        DeviceStatus locked = device.GetStatus();

        // Then
        Assert.Equal(AccessState.Open, open.AccessState);
        Assert.Equal(AccessState.Locked, locked.AccessState);
        Assert.False(locked.RequiresKeyFile);
    }

    [Fact]
    public void Given_saved_device_data_When_asking_the_status_Then_it_tells_them()
    {
        // Given
        _storage.VaultCopy = [1];
        _storage.DeviceData = DeviceData.Initial with
        {
            AccessState = AccessState.TamperedCopy,
            ConnectionState = ConnectionState.AwaitingProtection,
            UnadoptedProtectionNumber = 2,
            HasClipboardToClear = true,
            PendingChangeIds = [Guid.NewGuid(), Guid.NewGuid()],
        };
        using var access = new Access(_storage, new FakeClock());

        // When
        DeviceStatus status = new Device(access, _storage).GetStatus();

        // Then
        Assert.Equal(
            new DeviceStatus(
                AccessState.TamperedCopy,
                ConnectionState.AwaitingProtection,
                RequiresKeyFile: null,
                HasUnlockChanged: true,
                PendingChangeCount: 2,
                HasClipboardToClear: true),
            status);
    }
}
