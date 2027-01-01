namespace WhiteLightPassDesktop.Tests.Storage;

using System;
using System.IO;
using System.Linq;
using System.Text.Json;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.Storage;
using Xunit;

public sealed class FileDeviceStorageTests : IDisposable
{
    private const string ManualChecksVariable = "WLP_MANUAL_CHECKS";
    private const string FullDiskVariable = "WLP_FULL_DISK_DIR";

    private readonly TemporaryFolder _folder = new();
    private readonly FileDeviceStorage _storage;

    public FileDeviceStorageTests() => _storage = new FileDeviceStorage(_folder.Path);

    public void Dispose() => _folder.Dispose();

    [Fact]
    public void Given_a_new_device_When_reading_it_Then_there_is_nothing()
    {
        // Given, When
        Result<bool> hasCopy = _storage.HasVaultCopy();

        // Then
        Assert.False(hasCopy.Value);
        Assert.Null(_storage.ReadDeviceData());
        Assert.Equal(ErrorCode.StateNotAllowed, _storage.ReadVaultCopy().Error?.Code);
        Assert.True(_storage.DeleteDeviceData().IsSuccess);
    }

    [Fact]
    public void Given_a_saved_copy_When_saving_another_Then_only_the_new_one_is_left()
    {
        // Given
        _storage.WriteVaultCopy([1, 2, 3]);

        // When
        Result result = _storage.WriteVaultCopy([4, 5]);

        // Then
        Assert.True(result.IsSuccess);
        Assert.True(_storage.HasVaultCopy().Value);
        Assert.Equal<byte>([4, 5], _storage.ReadVaultCopy().Value);
        Assert.Equal([_folder.VaultPath], Directory.GetFiles(_folder.Path));
    }

    // US-001 QA-12
    [Fact]
    public void Given_a_copy_that_cannot_be_replaced_When_saving_another_Then_it_fails_and_the_first_one_stays()
    {
        // Given
        _storage.WriteVaultCopy([1, 2, 3]);
        Result result;
        using (new FileStream(_folder.VaultPath, FileMode.Open, FileAccess.Read, FileShare.None))
        {
            // When
            result = _storage.WriteVaultCopy([4, 5]);
        }

        // Then
        Assert.Equal(ErrorCode.NotSaved, result.Error?.Code);
        Assert.Equal<byte>([1, 2, 3], _storage.ReadVaultCopy().Value);
        Assert.Equal([_folder.VaultPath], Directory.GetFiles(_folder.Path));
    }

    // US-001 QA-12
    [Fact]
    public void Given_a_folder_that_cannot_be_created_When_saving_Then_it_fails_and_there_is_no_copy()
    {
        // Given
        File.WriteAllText(_folder.Path, "A file where the folder should be.");

        // When
        Result result = _storage.WriteVaultCopy([1]);

        // Then
        Assert.Equal(ErrorCode.NotSaved, result.Error?.Code);
        Assert.False(_storage.HasVaultCopy().Value);
    }

    [Fact]
    public void Given_a_copy_in_use_by_another_program_When_reading_it_Then_it_says_that_the_device_did_not_allow_it()
    {
        // Given
        _storage.WriteVaultCopy([1]);
        using var inUse = new FileStream(_folder.VaultPath, FileMode.Open, FileAccess.Read, FileShare.None);

        // When
        Result<byte[]> result = _storage.ReadVaultCopy();

        // Then
        Assert.Equal(ErrorCode.StateNotAllowed, result.Error?.Code);
        Assert.Equal([ErrorMessages.CopyNotReadable], result.Error?.Details);
        Assert.True(_storage.HasVaultCopy().Value);
    }

    [Fact]
    public void Given_device_data_When_saving_them_Then_they_are_read_the_same()
    {
        // Given
        var data = new DeviceData
        {
            AccessState = AccessState.TamperedCopy,
            ConnectionState = ConnectionState.AwaitingProtection,
            LockMinutes = 30,
            ClearSeconds = 10,
            HasClipboardToClear = true,
            ConfirmedProtectionId = Guid.NewGuid(),
            ConfirmedProtectionNumber = 7,
            UnadoptedProtectionNumber = 8,
            PendingChangeIds = [Guid.NewGuid(), Guid.NewGuid()],
        };

        // When
        _storage.WriteDeviceData(data);

        // Then
        DeviceData read = _storage.ReadDeviceData()!;
        Assert.Equal(data.PendingChangeIds, read.PendingChangeIds);
        Assert.Equal(data, read with { PendingChangeIds = data.PendingChangeIds });
    }

    // EST-42
    [Fact]
    public void Given_the_initial_data_When_saving_them_Then_the_file_has_the_agreed_names()
    {
        // Given, When
        _storage.WriteDeviceData(DeviceData.Initial with { AccessState = AccessState.Open });

        // Then
        using var json = JsonDocument.Parse(File.ReadAllText(_folder.DevicePath));
        Assert.Equal(
            """{"accessState":"LOCKED","connectionState":"DISCONNECTED","lockMinutes":5,"clearSeconds":20,"hasClipboardToClear":false,"confirmedProtectionId":null,"confirmedProtectionNumber":null,"unadoptedProtectionNumber":null,"pendingChangeIds":[]}""",
            JsonSerializer.Serialize(json.RootElement));
    }

    [Theory]
    [InlineData("")]
    [InlineData("{")]
    [InlineData("[]")]
    [InlineData("{}")]
    [InlineData("""{"accessState":"OTHER","connectionState":"DISCONNECTED","lockMinutes":5,"clearSeconds":20,"hasClipboardToClear":false,"confirmedProtectionId":null,"confirmedProtectionNumber":null,"unadoptedProtectionNumber":null,"pendingChangeIds":[]}""")]
    [InlineData("""{"accessState":"LOCKED","connectionState":"DISCONNECTED","lockMinutes":31,"clearSeconds":20,"hasClipboardToClear":false,"confirmedProtectionId":null,"confirmedProtectionNumber":null,"unadoptedProtectionNumber":null,"pendingChangeIds":[]}""")]
    public void Given_device_data_that_are_not_understood_When_reading_them_Then_there_are_none(string content)
    {
        // Given
        Directory.CreateDirectory(_folder.Path);
        File.WriteAllText(_folder.DevicePath, content);

        // When
        DeviceData? data = _storage.ReadDeviceData();

        // Then
        Assert.Null(data);
    }

    // US-001 QA-12, by hand: needs a removable disk and never fills the one of the system.
    [Fact]
    public void Given_a_full_disk_When_saving_Then_it_fails_without_a_copy_and_works_once_there_is_space()
    {
        // Given
        string? folder = Environment.GetEnvironmentVariable(FullDiskVariable);
        Assert.SkipUnless(
            Environment.GetEnvironmentVariable(ManualChecksVariable) is not null && folder is not null,
            $"Runs by hand, with {ManualChecksVariable} and {FullDiskVariable}.");
        string disk = Path.GetPathRoot(Path.GetFullPath(folder!))!;
        Assert.NotEqual(Path.GetPathRoot(Environment.SystemDirectory), disk, StringComparer.OrdinalIgnoreCase);
        Assert.NotEqual(Path.GetPathRoot(SourceTree.Desktop), disk, StringComparer.OrdinalIgnoreCase);
        byte[] copy = new byte[1_048_576];
        var storage = new FileDeviceStorage(folder!);
        Directory.CreateDirectory(folder!);
        string filler = Path.Combine(folder!, "wlp-fill.bin");

        // When
        Result whenFull;
        bool hadCopy;
        try
        {
            FillDisk(filler);
            whenFull = storage.WriteVaultCopy(copy);
            hadCopy = storage.HasVaultCopy().Value;
        }
        finally
        {
            File.Delete(filler);
        }

        Result withSpace = storage.WriteVaultCopy(copy);

        // Then
        Assert.Equal(ErrorCode.NotSaved, whenFull.Error?.Code);
        Assert.False(hadCopy);
        Assert.True(withSpace.IsSuccess);
        Assert.Equal(["vault.wlp"], Directory.GetFiles(folder!).Select(Path.GetFileName));
        File.Delete(Path.Combine(folder!, "vault.wlp"));
    }

    private static void FillDisk(string path)
    {
        using var filler = new FileStream(path, FileMode.CreateNew, FileAccess.Write, FileShare.None, bufferSize: 0);
        for (int blockSize = 64 * 1_048_576; blockSize >= 4_096; blockSize /= 2)
        {
            WriteUntilFull(filler, new byte[blockSize]);
        }
    }

    private static void WriteUntilFull(FileStream filler, byte[] block)
    {
        try
        {
            while (true)
            {
                filler.Write(block);
                filler.Flush(flushToDisk: true);
            }
        }
        catch (IOException)
        {
            // The disk has no space for a block of this size: the next one is smaller.
        }
    }
}
