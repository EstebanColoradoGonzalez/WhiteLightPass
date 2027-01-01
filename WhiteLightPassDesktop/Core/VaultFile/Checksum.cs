namespace WhiteLightPassDesktop.Core.VaultFile;

using System;
using NSec.Cryptography;

/// <summary>The last bytes of a copy: the BLAKE2b of everything before them. Finds damage without a key.</summary>
internal static class Checksum
{
    public const int Size = 32;

    public static void Write(Span<byte> copy) => HashAlgorithm.Blake2b_256.Hash(copy[..^Size], copy[^Size..]);

    public static bool IsValid(ReadOnlySpan<byte> copy) => HashAlgorithm.Blake2b_256.Verify(copy[..^Size], copy[^Size..]);
}
