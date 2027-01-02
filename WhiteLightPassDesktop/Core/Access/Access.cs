namespace WhiteLightPassDesktop.Core.Access;

using System;
using System.Security.Cryptography;
using System.Threading;
using System.Threading.Tasks;
using WhiteLightPassDesktop.Core.History;
using WhiteLightPassDesktop.Core.Storage;
using WhiteLightPassDesktop.Core.VaultFile;

/// <summary>Creates, opens and locks the vault. The only owner of the open vault and of its state (COM-03).</summary>
public sealed class Access : IDisposable
{
    private readonly IDeviceStorage _storage;
    private readonly KeyCalibration _calibration;

    // The operations that change something wait for each other: the vault is saved whole (blueprint, 6).
    private readonly SemaphoreSlim _turn = new(initialCount: 1, maxCount: 1);

    private OpenedVault? _openVault;

    public Access(IDeviceStorage storage, TimeProvider clock)
    {
        _storage = storage;
        _calibration = new KeyCalibration(clock);
        State = ReadInitialState();
    }

    public AccessState State { get; private set; }

    /// <summary>INT-02. Creates the only vault of the device, empty, and leaves it open.</summary>
    public Task<Result<AccessState>> CreateAsync(string passphrase, bool acceptsNoRecovery) =>
        RunInTurnAsync(() => Create(passphrase, acceptsNoRecovery));

    /// <summary>INT-04. Opens the copy of the device. There is no limit of attempts (RF-05).</summary>
    public Task<Result<AccessState>> UnlockAsync(string passphrase) => RunInTurnAsync(() => Unlock(passphrase));

    /// <summary>INT-05. Forgets the key and the content of the vault.</summary>
    public Task<Result<AccessState>> LockAsync() => RunInTurnAsync(Lock);

    public void Dispose()
    {
        _openVault?.Dispose();
        _turn.Dispose();
    }

    // The copy decides, so a sudden end between the two writes leaves nothing half done.
    private AccessState ReadInitialState()
    {
        Result<bool> hasCopy = _storage.HasVaultCopy();
        if (hasCopy.IsSuccess && !hasCopy.Value)
        {
            return AccessState.NoVault;
        }

        return _storage.ReadDeviceData()?.AccessState == AccessState.TamperedCopy
            ? AccessState.TamperedCopy
            : AccessState.Locked;
    }

    private async Task<Result<AccessState>> RunInTurnAsync(Func<Result<AccessState>> operation)
    {
        await _turn.WaitAsync().ConfigureAwait(false);
        try
        {
            return await Task.Run(operation).ConfigureAwait(false);
        }
        finally
        {
            _turn.Release();
        }
    }

    private Result<AccessState> Create(string passphrase, bool acceptsNoRecovery)
    {
        ContractError? rejection = RejectionOfCreate(passphrase, acceptsNoRecovery);
        if (rejection is not null)
        {
            return Result.Failure<AccessState>(rejection);
        }

        byte[] salt = RandomNumberGenerator.GetBytes(VaultKey.SaltSize);
        Result<CalibratedKey> calibrated = _calibration.DeriveNewKey(passphrase, salt);
        if (!calibrated.IsSuccess)
        {
            return Result.Failure<AccessState>(calibrated.Error);
        }

        OpenedVault vault = NewVault(calibrated.Value, salt);
        Result saved = SaveNewVault(vault);
        if (!saved.IsSuccess)
        {
            vault.Dispose();
            return Result.Failure<AccessState>(saved.Error);
        }

        return Open(vault);
    }

    private ContractError? RejectionOfCreate(string passphrase, bool acceptsNoRecovery)
    {
        // RES-02: there is only one vault.
        if (State != AccessState.NoVault)
        {
            return new ContractError(ErrorCode.VaultAlreadyExists, []);
        }

        if (passphrase.Length == 0)
        {
            return new ContractError(ErrorCode.InvalidData, [ErrorMessages.PassphraseMissing]);
        }

        // REG-07: nobody can recover the vault, and the user must know it before creating it.
        return acceptsNoRecovery
            ? null
            : new ContractError(ErrorCode.MissingConfirmation, [ErrorMessages.NoRecoveryWarning]);
    }

    private static OpenedVault NewVault(CalibratedKey calibrated, byte[] salt)
    {
        var header = new VaultHeader
        {
            VaultId = Guid.NewGuid(),
            ProtectionId = Guid.NewGuid(),
            KeySalt = [.. salt],
            KeyPasses = calibrated.Passes,
            KeyCheck = calibrated.Key.KeyCheck,
            Nonce = [.. RandomNumberGenerator.GetBytes(VaultFile.NonceSize)],
        };
        return new OpenedVault(header, calibrated.Key, History.Empty);
    }

    // The copy goes last: the vault exists from the moment it is saved.
    private Result SaveNewVault(OpenedVault vault)
    {
        DeviceData? previous = _storage.ReadDeviceData();
        Result savedDevice = _storage.WriteDeviceData(ForNewVault(previous ?? DeviceData.Initial));
        if (!savedDevice.IsSuccess)
        {
            return savedDevice;
        }

        Result savedCopy = _storage.WriteVaultCopy(VaultFile.Write(vault.Header, vault.Key, vault.History));
        if (!savedCopy.IsSuccess)
        {
            // If this fails too, nothing is lost: without a copy, the state is NO_VAULT anyway.
            _ = previous is null ? _storage.DeleteDeviceData() : _storage.WriteDeviceData(previous);
        }

        return savedCopy;
    }

    // What was known of another vault is not valid for this one (domain model, 2.5). The settings stay.
    private static DeviceData ForNewVault(DeviceData data) => data with
    {
        AccessState = AccessState.Locked,
        ConfirmedProtectionId = null,
        ConfirmedProtectionNumber = null,
        UnadoptedProtectionNumber = null,
        PendingChangeIds = [],
    };

    private Result<AccessState> Unlock(string passphrase)
    {
        if (State == AccessState.Open)
        {
            return Result.Success(State);
        }

        ContractError? rejection = RejectionOfUnlock(passphrase);
        if (rejection is not null)
        {
            return Result.Failure<AccessState>(rejection);
        }

        Result<byte[]> copy = _storage.ReadVaultCopy();
        if (!copy.IsSuccess)
        {
            return Result.Failure<AccessState>(copy.Error);
        }

        Result<OpenedVault> opened = VaultFile.Open(copy.Value, passphrase);
        if (opened.IsSuccess)
        {
            return Open(opened.Value);
        }

        if (opened.Error.Code == ErrorCode.TamperedCopy)
        {
            MarkAsTampered();
        }

        return Result.Failure<AccessState>(opened.Error);
    }

    private ContractError? RejectionOfUnlock(string passphrase) => State switch
    {
        AccessState.TamperedCopy => new ContractError(ErrorCode.TamperedCopy, []),
        not AccessState.Locked => new ContractError(ErrorCode.StateNotAllowed, []),
        _ when passphrase.Length == 0 => new ContractError(ErrorCode.InvalidData, [ErrorMessages.PassphraseMissing]),
        _ => null,
    };

    private Result<AccessState> Open(OpenedVault vault)
    {
        _openVault = vault;
        State = AccessState.Open;
        return Result.Success(State);
    }

    private void MarkAsTampered()
    {
        // Saved before it is shown, so a sudden end in between does not ask for the passphrase again.
        // If it cannot be saved, the next attempt after a restart finds it out again.
        _ = _storage.WriteDeviceData(
            (_storage.ReadDeviceData() ?? DeviceData.Initial) with { AccessState = AccessState.TamperedCopy });
        State = AccessState.TamperedCopy;
    }

    private Result<AccessState> Lock()
    {
        if (State == AccessState.Open)
        {
            _openVault?.Dispose();
            _openVault = null;
            State = AccessState.Locked;
        }

        return State == AccessState.Locked
            ? Result.Success(State)
            : Result.Failure<AccessState>(ErrorCode.StateNotAllowed);
    }
}
