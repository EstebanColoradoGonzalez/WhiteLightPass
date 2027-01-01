namespace WhiteLightPassDesktop.Core.Storage;

using System;
using System.Collections.Immutable;

/// <summary>Dispositivo of the domain model, without the cloud access, which is kept apart.</summary>
public sealed record DeviceData
{
    /// <summary>What a device has before it is used for the first time (domain model, 6.1).</summary>
    public static DeviceData Initial { get; } = new();

    public AccessState AccessState { get; init; } = AccessState.NoVault;

    public ConnectionState ConnectionState { get; init; } = ConnectionState.Disconnected;

    public int LockMinutes { get; init; } = 5;

    public int ClearSeconds { get; init; } = 20;

    public bool HasClipboardToClear { get; init; }

    public Guid? ConfirmedProtectionId { get; init; }

    public uint? ConfirmedProtectionNumber { get; init; }

    public uint? UnadoptedProtectionNumber { get; init; }

    public ImmutableArray<Guid> PendingChangeIds { get; init; } = [];
}
