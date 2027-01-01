namespace WhiteLightPassDesktop.Core.VaultFile;

using System;
using System.Buffers;
using System.Numerics;
using System.Security.Cryptography;
using WhiteLightPassDesktop.Core.History;

/// <summary>Turns a history into an encrypted copy and back. The format is in FORMAT.md.</summary>
public static class VaultFile
{
    public const int NonceSize = HeaderFormat.NonceSize;

    // RNF-07: the size only says which step the vault is in.
    private const int SmallestSize = 1_048_576;
    private const int TagSize = 16;

    /// <summary>Writes a copy. The nonce of the header must be new in every save.</summary>
    public static byte[] Write(VaultHeader header, VaultKey key, History history)
    {
        int headerSize = HeaderFormat.SizeOf(header);
        ArrayBufferWriter<byte> json = ContentFormat.Write(history);
        byte[] copy = new byte[SizeFor(headerSize + json.WrittenCount + TagSize + Checksum.Size)];
        HeaderFormat.Write(header, copy);

        byte[] content = new byte[copy.Length - headerSize - TagSize - Checksum.Size];
        ContentFormat.CopyPadded(json.WrittenSpan, content);
        key.Encrypt(
            header.Nonce.AsSpan(), copy.AsSpan(0, headerSize), content, copy.AsSpan(headerSize..^Checksum.Size));
        CryptographicOperations.ZeroMemory(content);
        json.Clear();

        Checksum.Write(copy);
        return copy;
    }

    /// <summary>Says what can be known of a copy without the master passphrase: rows 1 to 4 of FORMAT.md.</summary>
    public static Result<VaultHeader> Inspect(ReadOnlySpan<byte> copy) => Inspect(copy, out _);

    /// <summary>Opens a copy, in the reading order of FORMAT.md.</summary>
    public static Result<OpenedVault> Open(ReadOnlySpan<byte> copy, string passphrase)
    {
        Result<VaultHeader> inspected = Inspect(copy, out int headerSize);
        if (!inspected.IsSuccess)
        {
            return Result.Failure<OpenedVault>(inspected.Error);
        }

        VaultHeader header = inspected.Value;
        Result<VaultKey> derived = VaultKey.Derive(passphrase, header.KeySalt.AsSpan(), header.KeyPasses);
        if (!derived.IsSuccess)
        {
            return Result.Failure<OpenedVault>(derived.Error);
        }

        VaultKey key = derived.Value;
        if (!key.Matches(header.KeyCheck))
        {
            key.Dispose();
            return Result.Failure<OpenedVault>(ErrorCode.IncorrectUnlock);
        }

        History? history = ReadHistory(copy, headerSize, header, key);
        if (history is null)
        {
            key.Dispose();
            return Result.Failure<OpenedVault>(ErrorCode.TamperedCopy);
        }

        return Result.Success(new OpenedVault(header, key, history));
    }

    private static Result<VaultHeader> Inspect(ReadOnlySpan<byte> copy, out int headerSize)
    {
        headerSize = 0;
        if (!HasValidSize(copy.Length)
            || !HeaderFormat.HasSignature(copy)
            || !Checksum.IsValid(copy))
        {
            return Result.Failure<VaultHeader>(ErrorCode.TamperedCopy);
        }

        if (HeaderFormat.IsNewerVersion(copy))
        {
            return Result.Failure<VaultHeader>(ErrorCode.StateNotAllowed, ErrorMessages.NewerAppNeeded);
        }

        VaultHeader? header = HeaderFormat.Read(copy[..^(TagSize + Checksum.Size)], out headerSize);
        if (header is null)
        {
            return Result.Failure<VaultHeader>(ErrorCode.TamperedCopy);
        }

        // US-013 builds the key file. Until then, a copy that needs it comes from a newer application.
        return header.RequiresKeyFile
            ? Result.Failure<VaultHeader>(ErrorCode.StateNotAllowed, ErrorMessages.NewerAppNeeded)
            : Result.Success(header);
    }

    private static History? ReadHistory(ReadOnlySpan<byte> copy, int headerSize, VaultHeader header, VaultKey key)
    {
        byte[] content = new byte[copy.Length - headerSize - TagSize - Checksum.Size];
        try
        {
            bool isAuthentic = key.Decrypt(
                header.Nonce.AsSpan(), copy[..headerSize], copy[headerSize..^Checksum.Size], content);
            return isAuthentic ? ContentFormat.Read(content) : null;
        }
        finally
        {
            CryptographicOperations.ZeroMemory(content);
        }
    }

    private static bool HasValidSize(int size) => size >= SmallestSize && BitOperations.IsPow2(size);

    private static int SizeFor(int needed) =>
        Math.Max(SmallestSize, checked((int)BitOperations.RoundUpToPowerOf2((uint)needed)));
}
