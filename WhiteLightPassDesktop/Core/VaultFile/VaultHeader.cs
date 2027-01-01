namespace WhiteLightPassDesktop.Core.VaultFile;

using System;
using System.Collections.Immutable;

/// <summary>What a copy says without the master passphrase. Its bytes are in FORMAT.md.</summary>
public sealed record VaultHeader
{
    public required Guid VaultId { get; init; }

    public bool RequiresKeyFile { get; init; }

    public uint ProtectionLevel { get; init; } = 1;

    public required Guid ProtectionId { get; init; }

    public uint ProtectionNumber { get; init; } = 1;

    public uint ReplacedProtectionNumber { get; init; }

    public required ImmutableArray<byte> KeySalt { get; init; }

    public required int KeyPasses { get; init; }

    public required ImmutableArray<byte> KeyCheck { get; init; }

    public required ImmutableArray<byte> Nonce { get; init; }

    public ImmutableArray<string> PreviousFileIds { get; init; } = [];
}
