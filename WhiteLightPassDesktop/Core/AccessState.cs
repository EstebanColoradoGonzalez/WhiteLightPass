namespace WhiteLightPassDesktop.Core;

/// <summary>EstadoAcceso of the domain model.</summary>
public enum AccessState
{
    NoVault,
    Locked,
    Open,
    TamperedCopy,
    Removing,
}
