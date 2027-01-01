namespace WhiteLightPassDesktop.Tests.Access;

using System;
using System.Linq;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.VaultFile;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

public class KeyCalibrationTests
{
    private static readonly byte[] _salt = new byte[VaultKey.SaltSize];

    [Theory]
    [InlineData(60, 3, 40)]
    [InlineData(61, 3, 40)]
    [InlineData(59, 3, 41)]
    [InlineData(5_000, 3, VaultKey.MinKeyPasses)]
    [InlineData(800, 3, VaultKey.MinKeyPasses)]
    [InlineData(1, 3, VaultKey.MaxKeyPasses)]
    [InlineData(0, 3, VaultKey.MaxKeyPasses)]
    [InlineData(500, 40, 64)]
    public void Given_a_measured_time_When_choosing_the_passes_Then_they_take_the_target_within_the_limits(
        int milliseconds, int measuredPasses, int expected)
    {
        // Given
        var elapsed = TimeSpan.FromMilliseconds(milliseconds);

        // When
        int passes = KeyCalibration.PassesFor(elapsed, measuredPasses);

        // Then
        Assert.Equal(expected, passes);
    }

    [Fact]
    public void Given_two_measurements_When_deriving_a_new_key_Then_the_fastest_one_decides()
    {
        // Given
        var calibration = new KeyCalibration(Clock(1_000, 400, 800));

        // When
        using VaultKey key = Derive(calibration, out int passes);

        // Then
        Assert.Equal(6, passes);
    }

    [Fact]
    public void Given_a_key_that_was_too_fast_When_deriving_it_Then_the_passes_increase_until_it_is_slow_enough()
    {
        // Given
        FakeClock clock = Clock(800, 800, 400, 599, 600);

        // When
        using VaultKey key = Derive(new KeyCalibration(clock), out int passes);

        // Then: 3 passes, then 6, then 9.
        Assert.Equal(9, passes);
        Assert.Equal(5, clock.MeasurementCount);
    }

    [Fact]
    public void Given_a_key_that_is_always_too_fast_When_deriving_it_Then_it_stops_after_five_attempts()
    {
        // Given
        FakeClock clock = Clock([800, 800, .. Enumerable.Repeat(590, 10)]);

        // When
        using VaultKey key = Derive(new KeyCalibration(clock), out _);

        // Then
        Assert.Equal(2 + 5, clock.MeasurementCount);
    }

    [Fact]
    public void Given_a_calibrated_key_When_deriving_it_again_with_its_passes_Then_it_is_the_same()
    {
        // Given
        using VaultKey key = Derive(new KeyCalibration(Clock(400, 400, 800)), out int passes);

        // When
        using VaultKey again = VaultKey.Derive(TestVault.PassphraseA, _salt, passes).Value;

        // Then
        Assert.Equal(key.KeyCheck, again.KeyCheck);
    }

    private static VaultKey Derive(KeyCalibration calibration, out int passes)
    {
        CalibratedKey calibrated = calibration.DeriveNewKey(TestVault.PassphraseA, _salt).Value;
        passes = calibrated.Passes;
        return calibrated.Key;
    }

    private static FakeClock Clock(params int[] milliseconds) =>
        new([.. milliseconds.Select(value => TimeSpan.FromMilliseconds(value))]);
}
