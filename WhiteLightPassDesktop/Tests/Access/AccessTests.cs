namespace WhiteLightPassDesktop.Tests.Access;

using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Threading.Tasks;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Storage;
using WhiteLightPassDesktop.Tests.Storage;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

public class AccessTests
{
    private const int MiddlePosition = 524_288;

    private readonly InMemoryDeviceStorage _storage = new();

    public static TheoryData<string> UnusualPassphrases =>
    [
        "a",
        " ",
        "  Siete faros  ",
        "Ñandú 🐎 çedilla",
        string.Concat(Enumerable.Repeat("Siete faros miran al norte ", 38))[..1_000],
    ];

    public static TheoryData<string> IncorrectPassphrases =>
    [
        TestVault.PassphraseB,
        "canción verde bajo la lluvia 27",
        "Cancion verde bajo la lluvia 27",
        "Canción verde bajo la lluvia 27 ",
        "Canción verde bajo la lluvia 2",
    ];

    [Fact]
    public async Task Given_a_device_without_a_vault_When_creating_it_Then_it_is_saved_and_open()
    {
        // Given
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);

        // Then
        Assert.Equal(AccessState.Open, result.Value);
        Assert.Equal(AccessState.Open, access.State);
        Assert.NotNull(_storage.VaultCopy);
        Assert.Equal(DeviceData.Initial with { AccessState = AccessState.Locked }, _storage.DeviceData);
    }

    // US-001 QA-02. In Windows, the warning of QA-10 about the browser does not appear.
    [Fact]
    public async Task Given_a_warning_that_was_not_accepted_When_creating_Then_it_is_asked_and_nothing_is_saved()
    {
        // Given
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: false);

        // Then
        Assert.Equal(ErrorCode.MissingConfirmation, result.Error?.Code);
        Assert.Equal(
            ["Sin la frase maestra, nadie podrá recuperar la bóveda. No hay pistas ni otra forma de abrirla."],
            result.Error?.Details);
        AssertNoVault(access);
    }

    [Fact]
    public async Task Given_an_empty_passphrase_When_creating_Then_it_is_asked_before_the_warnings()
    {
        // Given
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.CreateAsync(string.Empty, acceptsNoRecovery: false);

        // Then
        Assert.Equal(ErrorCode.InvalidData, result.Error?.Code);
        Assert.Equal(["Falta la frase maestra"], result.Error?.Details);
        AssertNoVault(access);
    }

    // US-001 QA-04
    [Theory]
    [MemberData(nameof(UnusualPassphrases))]
    public async Task Given_an_unusual_passphrase_When_creating_and_coming_back_Then_it_opens(string passphrase)
    {
        // Given
        await CreateVaultAsync(passphrase);
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(passphrase);

        // Then
        Assert.Equal(AccessState.Open, result.Value);
    }

    // US-001 QA-05
    [Fact]
    public async Task Given_an_open_vault_When_starting_again_Then_it_is_locked_and_another_cannot_be_created()
    {
        // Given
        await CreateVaultAsync();
        byte[] copy = _storage.VaultCopy!;

        // When
        using Access access = NewAccess();
        AccessState state = access.State;
        Result<AccessState> result = await access.CreateAsync(TestVault.PassphraseB, acceptsNoRecovery: true);

        // Then
        Assert.Equal(AccessState.Locked, state);
        Assert.Equal(ErrorCode.VaultAlreadyExists, result.Error?.Code);
        Assert.Equal(copy, _storage.VaultCopy);
    }

    [Fact]
    public async Task Given_an_open_vault_When_locking_it_Then_it_needs_the_passphrase_again()
    {
        // Given
        using Access access = NewAccess();
        await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);

        // When
        Result<AccessState> locked = await access.LockAsync();
        Result<AccessState> lockedAgain = await access.LockAsync();

        // Then
        Assert.Equal(AccessState.Locked, locked.Value);
        Assert.Equal(AccessState.Locked, lockedAgain.Value);
        Assert.Equal(ErrorCode.IncorrectUnlock, (await access.UnlockAsync(TestVault.PassphraseB)).Error?.Code);
        Assert.Equal(AccessState.Open, (await access.UnlockAsync(TestVault.PassphraseA)).Value);
    }

    [Fact]
    public async Task Given_an_open_vault_When_unlocking_it_again_Then_it_answers_the_same()
    {
        // Given
        using Access access = NewAccess();
        await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);

        // When
        Result<AccessState> result = await access.UnlockAsync(TestVault.PassphraseB);

        // Then
        Assert.Equal(AccessState.Open, result.Value);
    }

    [Fact]
    public async Task Given_a_device_without_a_vault_When_unlocking_or_locking_Then_the_state_does_not_allow_it()
    {
        // Given
        using Access access = NewAccess();

        // When
        Result<AccessState> unlocked = await access.UnlockAsync(TestVault.PassphraseA);
        Result<AccessState> locked = await access.LockAsync();

        // Then
        Assert.Equal(ErrorCode.StateNotAllowed, unlocked.Error?.Code);
        Assert.Equal(ErrorCode.StateNotAllowed, locked.Error?.Code);
    }

    // US-001 QA-08
    [Theory]
    [MemberData(nameof(IncorrectPassphrases))]
    public async Task Given_a_locked_vault_When_giving_an_incorrect_passphrase_Then_it_stays_locked(string passphrase)
    {
        // Given
        await CreateVaultAsync();
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(passphrase);

        // Then
        Assert.Equal(ErrorCode.IncorrectUnlock, result.Error?.Code);
        Assert.Empty(result.Error!.Details);
        Assert.Equal(AccessState.Locked, access.State);
    }

    // US-001 QA-08
    [Fact]
    public async Task Given_a_locked_vault_When_giving_an_empty_passphrase_Then_it_is_asked_and_not_called_incorrect()
    {
        // Given
        await CreateVaultAsync();
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(string.Empty);

        // Then
        Assert.Equal(ErrorCode.InvalidData, result.Error?.Code);
        Assert.Equal(["Falta la frase maestra"], result.Error?.Details);
    }

    // US-001 QA-09
    [Fact]
    public async Task Given_twenty_incorrect_attempts_When_giving_the_right_passphrase_Then_it_opens()
    {
        // Given
        await CreateVaultAsync();
        using Access access = NewAccess();
        for (int i = 0; i < 20; i++)
        {
            Result<AccessState> attempt = await access.UnlockAsync(TestVault.PassphraseB);
            Assert.Equal(ErrorCode.IncorrectUnlock, attempt.Error?.Code);
        }

        // When
        Result<AccessState> result = await access.UnlockAsync(TestVault.PassphraseA);

        // Then
        Assert.Equal(AccessState.Open, result.Value);
    }

    // US-001 QA-12
    [Theory]
    [InlineData(true, false)]
    [InlineData(false, true)]
    public async Task Given_a_device_that_cannot_save_When_creating_Then_there_is_no_vault_and_it_can_be_retried(
        bool failsToSaveCopy, bool failsToSaveDeviceData)
    {
        // Given
        using Access access = NewAccess();
        _storage.FailsToSaveCopy = failsToSaveCopy;
        _storage.FailsToSaveDeviceData = failsToSaveDeviceData;

        // When
        Result<AccessState> failed = await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);

        // Then
        Assert.Equal(ErrorCode.NotSaved, failed.Error?.Code);
        AssertNoVault(access);
        using (Access restarted = NewAccess())
        {
            Assert.Equal(AccessState.NoVault, restarted.State);
        }

        _storage.FailsToSaveCopy = false;
        _storage.FailsToSaveDeviceData = false;
        Result<AccessState> retried = await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);
        Assert.Equal(AccessState.Open, retried.Value);
    }

    [Fact]
    public async Task Given_settings_from_before_When_the_copy_is_not_saved_Then_the_device_data_are_put_back()
    {
        // Given
        DeviceData previous = DeviceData.Initial with { LockMinutes = 12 };
        _storage.DeviceData = previous;
        _storage.FailsToSaveCopy = true;
        using Access access = NewAccess();

        // When
        await access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);

        // Then
        Assert.Equal(previous, _storage.DeviceData);
    }

    // US-001 QA-14
    [Theory]
    [InlineData(TestVault.PassphraseA, TestVault.PassphraseAWithSeparateAccent)]
    [InlineData(TestVault.PassphraseAWithSeparateAccent, TestVault.PassphraseA)]
    public async Task Given_a_vault_When_the_accent_is_written_in_another_way_Then_it_opens(string creates, string opens)
    {
        // Given
        await CreateVaultAsync(creates);
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(opens);

        // Then
        Assert.Equal(AccessState.Open, result.Value);
    }

    // US-001 QA-15, with the real storage
    [Fact]
    public async Task Given_a_copy_with_a_changed_byte_When_unlocking_it_Then_it_is_tampered_also_after_a_restart()
    {
        // Given
        using var folder = new TemporaryFolder();
        var storage = new FileDeviceStorage(folder.Path);
        byte[] copy = TestVault.Copy();
        byte[] altered = TestVault.Alter(
            copy, MiddlePosition, [(byte)(copy[MiddlePosition] ^ 1)], recalculateChecksum: false);
        storage.WriteVaultCopy(altered);
        storage.WriteDeviceData(DeviceData.Initial with { AccessState = AccessState.Locked });
        using var access = new Access(storage, new FakeClock());
        AccessState before = access.State;

        // When
        Result<AccessState> result = await access.UnlockAsync(TestVault.PassphraseA);

        // Then
        Assert.Equal(AccessState.Locked, before);
        Assert.Equal(ErrorCode.TamperedCopy, result.Error?.Code);
        Assert.Equal(AccessState.TamperedCopy, access.State);
        using var restarted = new Access(storage, new FakeClock());
        Assert.Equal(AccessState.TamperedCopy, restarted.State);
        Assert.Equal(ErrorCode.TamperedCopy, (await restarted.UnlockAsync(TestVault.PassphraseA)).Error?.Code);
        Assert.Equal(
            ErrorCode.VaultAlreadyExists,
            (await restarted.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true)).Error?.Code);
        Assert.Equal(altered, await File.ReadAllBytesAsync(folder.VaultPath, TestContext.Current.CancellationToken));
    }

    // Own case of the plan: whoever alters the passes does not choose how long the device works.
    [Fact]
    public async Task Given_a_copy_that_asks_for_513_passes_When_unlocking_it_Then_it_is_tampered_and_not_changed()
    {
        // Given
        byte[] altered = TestVault.Alter(
            TestVault.Copy(), TestVault.KeyPassesPosition, [0, 0, 2, 1], recalculateChecksum: true);
        _storage.VaultCopy = altered;
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(TestVault.PassphraseA);

        // Then
        Assert.Equal(ErrorCode.TamperedCopy, result.Error?.Code);
        Assert.Equal(AccessState.TamperedCopy, access.State);
        Assert.Equal(AccessState.TamperedCopy, _storage.DeviceData?.AccessState);
        Assert.Equal(altered, _storage.VaultCopy);
    }

    // US-001 QA-15
    [Fact]
    public async Task Given_a_tampered_copy_When_it_is_shown_Then_it_is_already_saved()
    {
        // Given
        _storage.VaultCopy = [1, 2, 3];
        using Access access = NewAccess();
        List<AccessState> states = [];
        _storage.DeviceDataWriting = () => states.Add(access.State);

        // When
        await access.UnlockAsync(TestVault.PassphraseA);

        // Then
        Assert.Equal([AccessState.Locked], states);
        Assert.Equal(AccessState.TamperedCopy, access.State);
    }

    [Fact]
    public async Task Given_a_tampered_copy_When_the_state_cannot_be_saved_Then_the_error_is_the_same()
    {
        // Given
        _storage.VaultCopy = [1, 2, 3];
        _storage.FailsToSaveDeviceData = true;
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(TestVault.PassphraseA);

        // Then
        Assert.Equal(ErrorCode.TamperedCopy, result.Error?.Code);
        Assert.Equal(AccessState.TamperedCopy, access.State);
    }

    [Fact]
    public async Task Given_a_copy_of_a_newer_version_When_unlocking_it_Then_it_asks_to_update_and_stays_locked()
    {
        // Given
        _storage.VaultCopy = TestVault.Alter(TestVault.Copy(), position: 8, [0, 2], recalculateChecksum: true);
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(TestVault.PassphraseA);

        // Then
        Assert.Equal(ErrorCode.StateNotAllowed, result.Error?.Code);
        Assert.Equal([ErrorMessages.NewerAppNeeded], result.Error?.Details);
        Assert.Equal(AccessState.Locked, access.State);
        Assert.Null(_storage.DeviceData);
    }

    [Fact]
    public async Task Given_a_device_that_does_not_let_read_When_starting_Then_it_is_locked_and_offers_no_new_vault()
    {
        // Given
        _storage.FailsToRead = true;
        using Access access = NewAccess();

        // When
        Result<AccessState> result = await access.UnlockAsync(TestVault.PassphraseA);

        // Then
        Assert.Equal(AccessState.Locked, access.State);
        Assert.Equal(ErrorCode.StateNotAllowed, result.Error?.Code);
        Assert.Equal([ErrorMessages.CopyNotReadable], result.Error?.Details);
    }

    // US-001 QA-19: what a sudden end between the two writes leaves.
    [Theory]
    [InlineData(AccessState.Locked)]
    [InlineData(AccessState.TamperedCopy)]
    public void Given_device_data_without_a_copy_When_starting_Then_there_is_no_vault(AccessState saved)
    {
        // Given
        _storage.DeviceData = DeviceData.Initial with { AccessState = saved };

        // When
        using Access access = NewAccess();

        // Then
        Assert.Equal(AccessState.NoVault, access.State);
    }

    [Theory]
    [InlineData(null)]
    [InlineData(AccessState.NoVault)]
    [InlineData(AccessState.Locked)]
    public void Given_a_copy_When_starting_Then_it_is_locked_whatever_the_device_data_say(AccessState? saved)
    {
        // Given
        _storage.VaultCopy = [1];
        _storage.DeviceData = saved is null ? null : DeviceData.Initial with { AccessState = saved.Value };

        // When
        using Access access = NewAccess();

        // Then
        Assert.Equal(AccessState.Locked, access.State);
    }

    [Fact]
    public async Task Given_two_requests_at_once_When_creating_Then_only_one_vault_is_made()
    {
        // Given
        using Access access = NewAccess();

        // When
        Result<AccessState>[] results = await Task.WhenAll(
            access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true),
            access.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true));

        // Then
        Assert.Single(results, result => result.IsSuccess);
        Assert.Single(results, result => result.Error?.Code == ErrorCode.VaultAlreadyExists);
        Assert.Equal(1, _storage.CopyWriteCount);
    }

    private Access NewAccess() => new(_storage, new FakeClock());

    private async Task CreateVaultAsync(string passphrase = TestVault.PassphraseA)
    {
        using Access access = NewAccess();
        Assert.True((await access.CreateAsync(passphrase, acceptsNoRecovery: true)).IsSuccess);
    }

    private void AssertNoVault(Access access)
    {
        Assert.Equal(AccessState.NoVault, access.State);
        Assert.Null(_storage.VaultCopy);
        Assert.Null(_storage.DeviceData);
    }
}
