namespace WhiteLightPassDesktop.Core.Storage;

using System;
using System.IO;
using System.Security;

/// <summary>Keeps the copy and the device data as files of a folder.</summary>
public sealed class FileDeviceStorage(string folder) : IDeviceStorage
{
    private const string VaultFileName = "vault.wlp";
    private const string DeviceFileName = "device.json";
    private const string TemporarySuffix = ".tmp";

    private readonly string _vaultPath = Path.Combine(folder, VaultFileName);
    private readonly string _devicePath = Path.Combine(folder, DeviceFileName);

    public Result<bool> HasVaultCopy()
    {
        try
        {
            // File.Exists would also answer "no" when the device denies the access.
            _ = File.GetAttributes(_vaultPath);
            return Result.Success(true);
        }
        catch (Exception exception) when (exception is FileNotFoundException or DirectoryNotFoundException)
        {
            return Result.Success(false);
        }
        catch (Exception exception) when (IsStorageFailure(exception))
        {
            return CopyNotReadable<bool>();
        }
    }

    public Result<byte[]> ReadVaultCopy()
    {
        try
        {
            return Result.Success(File.ReadAllBytes(_vaultPath));
        }
        catch (Exception exception) when (IsStorageFailure(exception))
        {
            return CopyNotReadable<byte[]>();
        }
    }

    public Result WriteVaultCopy(byte[] copy) => Write(_vaultPath, copy);

    public DeviceData? ReadDeviceData()
    {
        try
        {
            return DeviceDataFormat.Read(File.ReadAllBytes(_devicePath));
        }
        catch (Exception exception) when (IsStorageFailure(exception))
        {
            return null;
        }
    }

    public Result WriteDeviceData(DeviceData data) => Write(_devicePath, DeviceDataFormat.Write(data));

    public Result DeleteDeviceData() => TryDelete(_devicePath) ? Result.Success() : NotSaved();

    // RNF-10: the new file is complete and on the disk before it takes the place of the previous one.
    private Result Write(string path, byte[] content)
    {
        string temporaryPath = path + TemporarySuffix;
        try
        {
            Directory.CreateDirectory(folder);
            using (var file = new FileStream(temporaryPath, FileMode.Create, FileAccess.Write, FileShare.None))
            {
                file.Write(content);
                file.Flush(flushToDisk: true);
            }

            File.Move(temporaryPath, path, overwrite: true);
            return Result.Success();
        }
        catch (Exception exception) when (IsStorageFailure(exception))
        {
            // If it cannot be deleted either, the next save overwrites it.
            TryDelete(temporaryPath);
            return NotSaved();
        }
    }

    private static bool TryDelete(string path)
    {
        try
        {
            File.Delete(path);
            return true;
        }
        catch (DirectoryNotFoundException)
        {
            return true;
        }
        catch (Exception exception) when (IsStorageFailure(exception))
        {
            return false;
        }
    }

    private static bool IsStorageFailure(Exception exception) =>
        exception is IOException or UnauthorizedAccessException or SecurityException;

    private static Result NotSaved() => Result.Failure(new ContractError(ErrorCode.NotSaved, []));

    private static Result<T> CopyNotReadable<T>() =>
        Result.Failure<T>(ErrorCode.StateNotAllowed, ErrorMessages.CopyNotReadable);
}
