namespace WhiteLightPassDesktop.Core.Access;

using System;
using WhiteLightPassDesktop.Core.VaultFile;

/// <summary>Chooses how many passes make the key slow enough in this device (RNF-03).</summary>
public sealed class KeyCalibration(TimeProvider clock)
{
    private const int MaxAttempts = 5;
    private const int MeasurementCount = 2;

    // RNF-03 asks for 0.5 s. The margin keeps a later check from falling below it.
    private static readonly TimeSpan _targetTime = TimeSpan.FromSeconds(0.8);
    private static readonly TimeSpan _minAcceptedTime = TimeSpan.FromSeconds(0.6);

    /// <summary>Calculates the key of a new protection, with the passes that this device needs.</summary>
    public Result<CalibratedKey> DeriveNewKey(string passphrase, ReadOnlySpan<byte> salt)
    {
        int passes = VaultKey.MinKeyPasses;
        TimeSpan fastest = TimeSpan.MaxValue;
        for (int i = 0; i < MeasurementCount; i++)
        {
            Result<VaultKey> measured = DeriveTimed(passphrase, salt, passes, out TimeSpan elapsed);
            if (!measured.IsSuccess)
            {
                return Result.Failure<CalibratedKey>(measured.Error);
            }

            measured.Value.Dispose();
            fastest = elapsed < fastest ? elapsed : fastest;
        }

        passes = PassesFor(fastest, passes);
        for (int attempt = 1; ; attempt++)
        {
            Result<VaultKey> derived = DeriveTimed(passphrase, salt, passes, out TimeSpan elapsed);
            if (!derived.IsSuccess)
            {
                return Result.Failure<CalibratedKey>(derived.Error);
            }

            if (elapsed >= _minAcceptedTime || attempt == MaxAttempts || passes == VaultKey.MaxKeyPasses)
            {
                return Result.Success(new CalibratedKey(derived.Value, passes));
            }

            derived.Value.Dispose();
            passes = PassesFor(elapsed, passes);
        }
    }

    /// <summary>How many passes take the target time, if the measured ones took <paramref name="elapsed"/>.</summary>
    internal static int PassesFor(TimeSpan elapsed, int measuredPasses)
    {
        double needed = Math.Ceiling(measuredPasses * (_targetTime / elapsed));
        return (int)Math.Clamp(needed, VaultKey.MinKeyPasses, VaultKey.MaxKeyPasses);
    }

    private Result<VaultKey> DeriveTimed(
        string passphrase, ReadOnlySpan<byte> salt, int passes, out TimeSpan elapsed)
    {
        long start = clock.GetTimestamp();
        Result<VaultKey> result = VaultKey.Derive(passphrase, salt, passes);
        elapsed = clock.GetElapsedTime(start);
        return result;
    }
}

/// <summary>A new key and the passes that it took.</summary>
public sealed record CalibratedKey(VaultKey Key, int Passes)
{
    public override string ToString() => $"CalibratedKey({Passes} passes)";
}
