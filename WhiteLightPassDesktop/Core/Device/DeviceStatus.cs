namespace WhiteLightPassDesktop.Core.Device;

/// <summary>The answer of INT-01.</summary>
/// <param name="AccessState">If there is a vault and if it is open.</param>
/// <param name="ConnectionState">How the connection with the cloud is.</param>
/// <param name="RequiresKeyFile">Null without a vault or with a tampered copy. Until US-013, never true.</param>
/// <param name="HasUnlockChanged">Another device changed what opens the vault.</param>
/// <param name="PendingChangeCount">Changes that did not reach the cloud yet.</param>
/// <param name="HasClipboardToClear">A copied value is still to be cleared.</param>
public sealed record DeviceStatus(
    AccessState AccessState,
    ConnectionState ConnectionState,
    bool? RequiresKeyFile,
    bool HasUnlockChanged,
    int PendingChangeCount,
    bool HasClipboardToClear);
