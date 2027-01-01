namespace WhiteLightPassDesktop.Core.VaultFile;

using System;
using System.Collections.Immutable;
using System.Security.Cryptography;
using System.Text;
using NSec.Cryptography;

/// <summary>The key of an open vault, in protected memory of libsodium until it is disposed (ADR-010).</summary>
public sealed class VaultKey : IDisposable
{
    /// <summary>The fewest passes of Argon2id that a copy may ask for.</summary>
    public const int MinKeyPasses = 3;

    /// <summary>The most passes. Without it, whoever alters a copy chooses how long the device works.</summary>
    public const int MaxKeyPasses = 512;

    public const int SaltSize = HeaderFormat.SaltSize;

    private const int KeyMemoryKibibytes = 65_536;

    private readonly Key _encryptionKey;

    private VaultKey(Key encryptionKey, ImmutableArray<byte> keyCheck)
    {
        _encryptionKey = encryptionKey;
        KeyCheck = keyCheck;
    }

    /// <summary>Proves that a passphrase is the right one. Goes in the header, in sight of anyone.</summary>
    public ImmutableArray<byte> KeyCheck { get; }

    private static ReadOnlySpan<byte> EncryptionKeyLabel => "WhiteLightPass/v1/encryption-key"u8;

    private static ReadOnlySpan<byte> KeyCheckLabel => "WhiteLightPass/v1/key-check"u8;

    /// <summary>Calculates the key. Slow on purpose: that is what stops whoever tries to guess (RNF-03).</summary>
    public static Result<VaultKey> Derive(string passphrase, ReadOnlySpan<byte> salt, int passes)
    {
        ArgumentOutOfRangeException.ThrowIfLessThan(passes, MinKeyPasses);
        ArgumentOutOfRangeException.ThrowIfGreaterThan(passes, MaxKeyPasses);
        var argon2 = PasswordBasedKeyDerivationAlgorithm.Argon2id(new Argon2Parameters
        {
            DegreeOfParallelism = 1,
            MemorySize = KeyMemoryKibibytes,
            NumberOfPasses = passes,
        });
        byte[] passphraseBytes = ToBytes(passphrase);
        try
        {
            using Key accessKey = argon2.DeriveKey(passphraseBytes, salt, MacAlgorithm.Blake2b_256);
            return Result.Success(FromAccessKey(accessKey));
        }
        catch (Exception exception) when (exception is CryptographicException or OutOfMemoryException)
        {
            // libsodium only fails here when the device does not give it the memory.
            return Result.Failure<VaultKey>(ErrorCode.StateNotAllowed, ErrorMessages.NotEnoughMemory);
        }
        finally
        {
            CryptographicOperations.ZeroMemory(passphraseBytes);
        }
    }

    public void Dispose() => _encryptionKey.Dispose();

    public override string ToString() => nameof(VaultKey);

    internal bool Matches(ImmutableArray<byte> keyCheck) =>
        CryptographicOperations.FixedTimeEquals(KeyCheck.AsSpan(), keyCheck.AsSpan());

    internal void Encrypt(
        ReadOnlySpan<byte> nonce, ReadOnlySpan<byte> associatedData, ReadOnlySpan<byte> content, Span<byte> encrypted) =>
        AeadAlgorithm.XChaCha20Poly1305.Encrypt(_encryptionKey, nonce, associatedData, content, encrypted);

    internal bool Decrypt(
        ReadOnlySpan<byte> nonce, ReadOnlySpan<byte> associatedData, ReadOnlySpan<byte> encrypted, Span<byte> content) =>
        AeadAlgorithm.XChaCha20Poly1305.Decrypt(_encryptionKey, nonce, associatedData, encrypted, content);

    private static VaultKey FromAccessKey(Key accessKey)
    {
        MacAlgorithm blake2b = MacAlgorithm.Blake2b_256;
        Span<byte> encryptionKey = stackalloc byte[blake2b.MacSize];
        try
        {
            blake2b.Mac(accessKey, EncryptionKeyLabel, encryptionKey);
            return new VaultKey(
                Key.Import(AeadAlgorithm.XChaCha20Poly1305, encryptionKey, KeyBlobFormat.RawSymmetricKey),
                [.. blake2b.Mac(accessKey, KeyCheckLabel)]);
        }
        finally
        {
            CryptographicOperations.ZeroMemory(encryptionKey);
        }
    }

    // Each language treats a lone surrogate in its own way, so it becomes U+FFFD before anything else.
    private static byte[] ToBytes(string passphrase)
    {
        var wellFormed = new StringBuilder(passphrase.Length);
        foreach (Rune rune in passphrase.EnumerateRunes())
        {
            wellFormed.Append(rune);
        }

        return Encoding.UTF8.GetBytes(wellFormed.ToString().Normalize(NormalizationForm.FormC));
    }
}
