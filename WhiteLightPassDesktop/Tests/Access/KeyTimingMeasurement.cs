namespace WhiteLightPassDesktop.Tests.Access;

using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Linq;
using System.Threading.Tasks;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.VaultFile;
using WhiteLightPassDesktop.Tests.Storage;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

/// <summary>Measures the real time of this device (EST-38). Runs by hand, and alone.</summary>
public class KeyTimingMeasurement(ITestOutputHelper output)
{
    private const string ManualChecksVariable = "WLP_MANUAL_CHECKS";
    private const int ChecksPerPassphrase = 10;

    private static readonly TimeSpan _minTime = TimeSpan.FromSeconds(0.5);
    private static readonly TimeSpan _maxTimeWithMostPasses = TimeSpan.FromSeconds(60);

    // US-001 QA-11. One test for both measures, so they never compete for the processor.
    [Fact]
    public async Task Given_a_vault_of_this_device_When_checking_passphrases_Then_none_takes_less_than_half_a_second()
    {
        // Given
        Assert.SkipUnless(
            Environment.GetEnvironmentVariable(ManualChecksVariable) is not null,
            $"Runs by hand, with {ManualChecksVariable}.");
        var storage = new InMemoryDeviceStorage();
        using (var creator = new Access(storage, TimeProvider.System))
        {
            Assert.True((await creator.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true)).IsSuccess);
        }

        VaultHeader header = VaultFile.Inspect(storage.VaultCopy!).Value;
        using var access = new Access(storage, TimeProvider.System);

        // When
        List<TimeSpan> times = [];
        for (int i = 0; i < ChecksPerPassphrase; i++)
        {
            times.Add(await MeasureAsync(access, TestVault.PassphraseA, isCorrect: true));
            await access.LockAsync();
            times.Add(await MeasureAsync(access, TestVault.PassphraseB, isCorrect: false));
        }

        long start = Stopwatch.GetTimestamp();
        VaultKey.Derive(TestVault.PassphraseA, header.KeySalt.AsSpan(), VaultKey.MaxKeyPasses).Value.Dispose();
        TimeSpan withMostPasses = Stopwatch.GetElapsedTime(start);

        // Then
        output.WriteLine($"Passes: {header.KeyPasses}");
        output.WriteLine($"Fastest check: {times.Min().TotalSeconds:F3} s; slowest: {times.Max().TotalSeconds:F3} s");
        output.WriteLine($"With {VaultKey.MaxKeyPasses} passes: {withMostPasses.TotalSeconds:F1} s");
        Assert.All(times, time => Assert.True(time >= _minTime, $"{time.TotalSeconds:F3} s"));
        Assert.True(withMostPasses <= _maxTimeWithMostPasses, $"{withMostPasses.TotalSeconds:F1} s");
    }

    private static async Task<TimeSpan> MeasureAsync(Access access, string passphrase, bool isCorrect)
    {
        long start = Stopwatch.GetTimestamp();
        Result<AccessState> result = await access.UnlockAsync(passphrase);
        TimeSpan elapsed = Stopwatch.GetElapsedTime(start);
        Assert.Equal(isCorrect, result.IsSuccess);
        return elapsed;
    }
}
