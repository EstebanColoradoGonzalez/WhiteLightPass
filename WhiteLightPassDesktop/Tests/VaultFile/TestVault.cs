namespace WhiteLightPassDesktop.Tests.VaultFile;

using System;
using System.Collections.Immutable;
using System.Linq;
using NSec.Cryptography;
using WhiteLightPassDesktop.Core.History;
using WhiteLightPassDesktop.Core.VaultFile;

/// <summary>Invented vaults for the tests (EST-39). They use the fewest passes, to be fast.</summary>
internal static class TestVault
{
    /// <summary>Frase A of the test cases.</summary>
    public const string PassphraseA = "Canci\u00F3n verde bajo la lluvia 27";

    /// <summary>Frase A with the accent as a separate character.</summary>
    public const string PassphraseAWithSeparateAccent = "Cancio\u0301n verde bajo la lluvia 27";

    /// <summary>Frase B of the test cases.</summary>
    public const string PassphraseB = "Siete faros miran al norte";

    public const int ChecksumSize = 32;
    public const int KeyPassesPosition = 71;

    private static readonly ImmutableArray<byte> _salt = [.. Enumerable.Range(1, VaultKey.SaltSize).Select(x => (byte)x)];

    public static VaultKey Key(string passphrase = PassphraseA) =>
        VaultKey.Derive(passphrase, _salt.AsSpan(), VaultKey.MinKeyPasses).Value;

    public static VaultHeader Header(VaultKey key, int keyPasses = VaultKey.MinKeyPasses) => new()
    {
        VaultId = new Guid("3f0c2a51-7c1e-4d6b-9a37-5b1d2e8f4c60"),
        ProtectionId = new Guid("a1b2c3d4-e5f6-4789-8abc-def012345678"),
        KeySalt = _salt,
        KeyPasses = keyPasses,
        KeyCheck = key.KeyCheck,
        Nonce = [.. Enumerable.Range(1, VaultFile.NonceSize).Select(x => (byte)x)],
    };

    public static byte[] Copy(string passphrase = PassphraseA, History? history = null)
    {
        using VaultKey key = Key(passphrase);
        return VaultFile.Write(Header(key), key, history ?? History.Empty);
    }

    /// <summary>Another copy with some bytes replaced, as whoever alters it on purpose would leave it.</summary>
    public static byte[] Alter(byte[] copy, int position, byte[] value, bool recalculateChecksum)
    {
        byte[] altered = [.. copy];
        value.CopyTo(altered, position);
        if (recalculateChecksum)
        {
            HashAlgorithm.Blake2b_256.Hash(altered.AsSpan(..^ChecksumSize), altered.AsSpan(^ChecksumSize..));
        }

        return altered;
    }
}
