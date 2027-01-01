namespace WhiteLightPassDesktop.Tests.Storage;

using System;
using System.Diagnostics;
using System.IO;
using System.IO.Pipes;
using System.Threading;
using System.Threading.Tasks;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Storage;
using WhiteLightPassDesktop.Tests.Access;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

/// <summary>Another process saves new vaults without stopping, until it is killed.</summary>
public class CrashDuringSaveTests
{
    private const string FolderVariable = "WLP_CRASH_FOLDER";
    private const string PipeVariable = "WLP_CRASH_PIPE";
    private const int SavesBeforeKill = 3;

    // Only reached if the other process does not start, so the test fails instead of waiting for ever.
    private static readonly TimeSpan _startLimit = TimeSpan.FromSeconds(30);

    // US-001 QA-19
    [Theory]
    [InlineData(0)]
    [InlineData(1)]
    [InlineData(2)]
    [InlineData(4)]
    [InlineData(6)]
    [InlineData(8)]
    [InlineData(11)]
    [InlineData(15)]
    public async Task Given_a_process_that_saves_When_it_is_killed_Then_each_vault_is_complete_or_is_not_there(
        int millisecondsAfterSave)
    {
        // Given
        using var folder = new TemporaryFolder();
        string pipeName = $"wlp-{Guid.NewGuid():N}";
        using var pipe = new NamedPipeServerStream(pipeName, PipeDirection.In);
        using Process saver = StartSaver(folder.Path, pipeName);
        try
        {
            using var limit = CancellationTokenSource.CreateLinkedTokenSource(TestContext.Current.CancellationToken);
            limit.CancelAfter(_startLimit);
            await pipe.WaitForConnectionAsync(limit.Token);
            for (int i = 0; i < SavesBeforeKill; i++)
            {
                Assert.NotEqual(-1, pipe.ReadByte());
            }

            // When
            long start = Stopwatch.GetTimestamp();
            while (Stopwatch.GetElapsedTime(start).TotalMilliseconds < millisecondsAfterSave)
            {
                // Spins to hit the moment: a wait of the system is less exact than a save.
            }
        }
        finally
        {
            saver.Kill();
            await saver.WaitForExitAsync(TestContext.Current.CancellationToken);
        }

        // Then
        string[] devices = Directory.GetDirectories(folder.Path);
        Assert.True(devices.Length >= SavesBeforeKill);
        Assert.All(devices, device => AssertCompleteOrAbsent(device, wasConfirmed: IsConfirmed(device)));
    }

    /// <summary>Not a test: what the other process runs. Alone, it is skipped.</summary>
    [Fact]
    public void Saver()
    {
        string? folder = Environment.GetEnvironmentVariable(FolderVariable);
        string? pipeName = Environment.GetEnvironmentVariable(PipeVariable);
        Assert.SkipWhen(folder is null || pipeName is null, "Only runs inside the process that is killed.");
        byte[] copy = TestVault.Copy();
        using var pipe = new NamedPipeClientStream(".", pipeName!, PipeDirection.Out);
        pipe.Connect();
        for (int i = 0; ; i++)
        {
            string device = Path.Combine(folder!, $"{i:D6}");
            var storage = new FileDeviceStorage(device);
            Assert.True(storage.WriteDeviceData(DeviceData.Initial with { AccessState = AccessState.Locked }).IsSuccess);
            Assert.True(storage.WriteVaultCopy(copy).IsSuccess);
            File.WriteAllBytes(ConfirmationOf(device), []);
            pipe.WriteByte(1);
        }
    }

    private static Process StartSaver(string folder, string pipeName)
    {
        var start = new ProcessStartInfo(Environment.ProcessPath!)
        {
            UseShellExecute = false,
            CreateNoWindow = true,
            RedirectStandardOutput = true,
        };
        if (Path.GetFileNameWithoutExtension(Environment.ProcessPath) == "dotnet")
        {
            start.ArgumentList.Add(typeof(CrashDuringSaveTests).Assembly.Location);
        }

        start.ArgumentList.Add("-method");
        start.ArgumentList.Add($"{typeof(CrashDuringSaveTests).FullName}.{nameof(Saver)}");
        start.Environment[FolderVariable] = folder;
        start.Environment[PipeVariable] = pipeName;
        return Process.Start(start)!;
    }

    private static void AssertCompleteOrAbsent(string device, bool wasConfirmed)
    {
        using var access = new Access(new FileDeviceStorage(device), new FakeClock());
        if (access.State == AccessState.NoVault)
        {
            Assert.False(wasConfirmed, $"{device} was confirmed and has no vault.");
            return;
        }

        Result<AccessState> result = access.UnlockAsync(TestVault.PassphraseA).GetAwaiter().GetResult();
        Assert.True(result.IsSuccess, $"{device}: {result.Error}");
    }

    private static string ConfirmationOf(string device) => device + ".confirmed";

    private static bool IsConfirmed(string device) => File.Exists(ConfirmationOf(device));
}
