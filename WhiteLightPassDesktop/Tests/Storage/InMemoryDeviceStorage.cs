namespace WhiteLightPassDesktop.Tests.Storage;

using System;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.Storage;

/// <summary>The storage of the tests. It can be told to fail.</summary>
internal sealed class InMemoryDeviceStorage : IDeviceStorage
{
    public byte[]? VaultCopy { get; set; }

    public DeviceData? DeviceData { get; set; }

    public bool FailsToSaveCopy { get; set; }

    public bool FailsToSaveDeviceData { get; set; }

    public bool FailsToRead { get; set; }

    /// <summary>Told just before the device data are written, also if that fails.</summary>
    public Action? DeviceDataWriting { get; set; }

    public int CopyWriteCount { get; private set; }

    public Result<bool> HasVaultCopy() => FailsToRead ? CopyNotReadable<bool>() : Result.Success(VaultCopy is not null);

    public Result<byte[]> ReadVaultCopy() =>
        FailsToRead || VaultCopy is null ? CopyNotReadable<byte[]>() : Result.Success<byte[]>([.. VaultCopy]);

    public Result WriteVaultCopy(byte[] copy)
    {
        if (FailsToSaveCopy)
        {
            return NotSaved();
        }

        VaultCopy = [.. copy];
        CopyWriteCount++;
        return Result.Success();
    }

    public DeviceData? ReadDeviceData() => DeviceData;

    public Result WriteDeviceData(DeviceData data)
    {
        DeviceDataWriting?.Invoke();
        if (FailsToSaveDeviceData)
        {
            return NotSaved();
        }

        DeviceData = data;
        return Result.Success();
    }

    public Result DeleteDeviceData()
    {
        DeviceData = null;
        return Result.Success();
    }

    private static Result NotSaved() => Result.Failure(new ContractError(ErrorCode.NotSaved, []));

    private static Result<T> CopyNotReadable<T>() =>
        Result.Failure<T>(ErrorCode.StateNotAllowed, ErrorMessages.CopyNotReadable);
}
