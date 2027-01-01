namespace WhiteLightPassDesktop.Core.History;

using System;
using System.Collections.Immutable;

/// <summary>Something that happened to a credential or a group. Holds secrets (EST-30).</summary>
public sealed record Change(
    Guid Id,
    ChangeType Type,
    Guid? CredentialId,
    Guid? GroupId,
    long Timestamp,
    ImmutableArray<Guid> PreviousChangeIds,
    ImmutableArray<FieldValue> Values,
    ImmutableArray<ErasedValue> ErasedValues)
{
    public override string ToString() => $"Change({Id}, {Type})";
}

/// <summary>A value set by a change. Holds a secret (EST-30).</summary>
public sealed record FieldValue(Field Field, string Content)
{
    public override string ToString() => $"FieldValue({Field})";
}

/// <summary>A previous value that a change removed for ever.</summary>
public sealed record ErasedValue(Guid ChangeId, Field Field);
