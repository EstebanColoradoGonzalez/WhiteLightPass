namespace WhiteLightPassDesktop.Core;

/// <summary>EstadoConexion of the domain model.</summary>
public enum ConnectionState
{
    Disconnected,
    Connected,
    AwaitingProtection,
    CloudTampered,
    CloudCopyMissing,
}
