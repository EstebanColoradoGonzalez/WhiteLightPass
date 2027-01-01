namespace WhiteLightPassDesktop.Core.VaultFile;

using System;
using System.Buffers.Binary;
using System.Collections.Immutable;
using System.Linq;
using System.Text;

/// <summary>The signature and the header as bytes, with the positions of FORMAT.md.</summary>
internal static class HeaderFormat
{
    public const int SaltSize = 16;
    public const int KeyCheckSize = 32;
    public const int NonceSize = 24;

    private const ushort CurrentVersion = 1;
    private const int GuidSize = 16;
    private const int IdLengthSize = 2;

    private const int FormatVersionPosition = 8;
    private const int VaultIdPosition = 10;
    private const int RequiresKeyFilePosition = 26;
    private const int ProtectionLevelPosition = 27;
    private const int ProtectionIdPosition = 31;
    private const int ProtectionNumberPosition = 47;
    private const int ReplacedProtectionNumberPosition = 51;
    private const int KeySaltPosition = 55;
    private const int KeyPassesPosition = 71;
    private const int KeyCheckPosition = 75;
    private const int NoncePosition = 107;
    private const int PreviousFileIdCountPosition = 131;
    private const int PreviousFileIdsPosition = 133;

    private static readonly UTF8Encoding _strictUtf8 =
        new(encoderShouldEmitUTF8Identifier: false, throwOnInvalidBytes: true);

    private static ReadOnlySpan<byte> Signature => "WLPVAULT"u8;

    public static bool HasSignature(ReadOnlySpan<byte> copy) => copy.StartsWith(Signature);

    public static bool IsNewerVersion(ReadOnlySpan<byte> copy) => ReadVersion(copy) > CurrentVersion;

    public static int SizeOf(VaultHeader header) =>
        PreviousFileIdsPosition + header.PreviousFileIds.Sum(id => IdLengthSize + _strictUtf8.GetByteCount(id));

    public static void Write(VaultHeader header, Span<byte> copy)
    {
        Signature.CopyTo(copy);
        BinaryPrimitives.WriteUInt16BigEndian(copy[FormatVersionPosition..], CurrentVersion);
        WriteGuid(copy[VaultIdPosition..], header.VaultId);
        copy[RequiresKeyFilePosition] = header.RequiresKeyFile ? (byte)1 : (byte)0;
        BinaryPrimitives.WriteUInt32BigEndian(copy[ProtectionLevelPosition..], header.ProtectionLevel);
        WriteGuid(copy[ProtectionIdPosition..], header.ProtectionId);
        BinaryPrimitives.WriteUInt32BigEndian(copy[ProtectionNumberPosition..], header.ProtectionNumber);
        BinaryPrimitives.WriteUInt32BigEndian(copy[ReplacedProtectionNumberPosition..], header.ReplacedProtectionNumber);
        header.KeySalt.AsSpan().CopyTo(copy.Slice(KeySaltPosition, SaltSize));
        BinaryPrimitives.WriteUInt32BigEndian(copy[KeyPassesPosition..], (uint)header.KeyPasses);
        header.KeyCheck.AsSpan().CopyTo(copy.Slice(KeyCheckPosition, KeyCheckSize));
        header.Nonce.AsSpan().CopyTo(copy.Slice(NoncePosition, NonceSize));
        WritePreviousFileIds(copy, header.PreviousFileIds);
    }

    /// <summary>Reads the header, or answers null if a value is outside the table of FORMAT.md.</summary>
    /// <param name="copy">The copy without what follows the encrypted content.</param>
    /// <param name="size">How many bytes the signature and the header take.</param>
    public static VaultHeader? Read(ReadOnlySpan<byte> copy, out int size)
    {
        size = 0;
        uint keyPasses = BinaryPrimitives.ReadUInt32BigEndian(copy[KeyPassesPosition..]);
        if (ReadVersion(copy) != CurrentVersion
            || copy[RequiresKeyFilePosition] > 1
            || keyPasses is < VaultKey.MinKeyPasses or > VaultKey.MaxKeyPasses)
        {
            return null;
        }

        var header = new VaultHeader
        {
            VaultId = ReadGuid(copy[VaultIdPosition..]),
            RequiresKeyFile = copy[RequiresKeyFilePosition] == 1,
            ProtectionLevel = BinaryPrimitives.ReadUInt32BigEndian(copy[ProtectionLevelPosition..]),
            ProtectionId = ReadGuid(copy[ProtectionIdPosition..]),
            ProtectionNumber = BinaryPrimitives.ReadUInt32BigEndian(copy[ProtectionNumberPosition..]),
            ReplacedProtectionNumber = BinaryPrimitives.ReadUInt32BigEndian(copy[ReplacedProtectionNumberPosition..]),
            KeySalt = [.. copy.Slice(KeySaltPosition, SaltSize)],
            KeyPasses = (int)keyPasses,
            KeyCheck = [.. copy.Slice(KeyCheckPosition, KeyCheckSize)],
            Nonce = [.. copy.Slice(NoncePosition, NonceSize)],
        };
        if (!IsRandomGuid(header.VaultId) || !IsRandomGuid(header.ProtectionId)
            || header.ProtectionLevel == 0 || header.ProtectionNumber == 0)
        {
            return null;
        }

        ImmutableArray<string>? previousFileIds = ReadPreviousFileIds(copy, out size);
        return previousFileIds is null ? null : header with { PreviousFileIds = previousFileIds.Value };
    }

    private static ushort ReadVersion(ReadOnlySpan<byte> copy) =>
        BinaryPrimitives.ReadUInt16BigEndian(copy[FormatVersionPosition..]);

    private static void WriteGuid(Span<byte> target, Guid value) =>
        value.TryWriteBytes(target, bigEndian: true, out _);

    private static Guid ReadGuid(ReadOnlySpan<byte> source) => new(source[..GuidSize], bigEndian: true);

    private static bool IsRandomGuid(Guid value) => value.Version == 4 && value.Variant is >= 0x8 and <= 0xB;

    private static void WritePreviousFileIds(Span<byte> copy, ImmutableArray<string> ids)
    {
        BinaryPrimitives.WriteUInt16BigEndian(copy[PreviousFileIdCountPosition..], checked((ushort)ids.Length));
        int position = PreviousFileIdsPosition;
        foreach (string id in ids)
        {
            int length = _strictUtf8.GetBytes(id, copy[(position + IdLengthSize)..]);
            BinaryPrimitives.WriteUInt16BigEndian(copy[position..], checked((ushort)length));
            position += IdLengthSize + length;
        }
    }

    private static ImmutableArray<string>? ReadPreviousFileIds(ReadOnlySpan<byte> copy, out int end)
    {
        int count = BinaryPrimitives.ReadUInt16BigEndian(copy[PreviousFileIdCountPosition..]);
        ImmutableArray<string>.Builder ids = ImmutableArray.CreateBuilder<string>();
        end = PreviousFileIdsPosition;
        for (int i = 0; i < count; i++)
        {
            if (end + IdLengthSize > copy.Length)
            {
                return null;
            }

            int length = BinaryPrimitives.ReadUInt16BigEndian(copy[end..]);
            end += IdLengthSize;
            if (end + length > copy.Length || !TryReadText(copy.Slice(end, length), out string id))
            {
                return null;
            }

            ids.Add(id);
            end += length;
        }

        return ids.ToImmutable();
    }

    private static bool TryReadText(ReadOnlySpan<byte> bytes, out string text)
    {
        try
        {
            text = _strictUtf8.GetString(bytes);
            return true;
        }
        catch (DecoderFallbackException)
        {
            text = string.Empty;
            return false;
        }
    }
}
