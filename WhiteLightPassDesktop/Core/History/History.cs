namespace WhiteLightPassDesktop.Core.History;

using System.Collections.Immutable;

/// <summary>Every change of the vault, in memory. Holds secrets (EST-30).</summary>
public sealed class History(ImmutableArray<Change> changes)
{
    public static History Empty { get; } = new([]);

    public ImmutableArray<Change> Changes { get; } = changes;

    public override string ToString() => $"History({Changes.Length} changes)";
}
