namespace WhiteLightPassDesktop.Core.VaultFile;

using System;
using WhiteLightPassDesktop.Core.History;

/// <summary>A copy that was opened: its header, its key and its changes. Holds secrets (EST-30).</summary>
public sealed class OpenedVault(VaultHeader header, VaultKey key, History history) : IDisposable
{
    public VaultHeader Header { get; } = header;

    public VaultKey Key { get; } = key;

    public History History { get; } = history;

    public void Dispose() => Key.Dispose();

    public override string ToString() => $"OpenedVault({Header.VaultId})";
}
