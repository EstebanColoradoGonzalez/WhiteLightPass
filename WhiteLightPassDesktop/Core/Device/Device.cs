namespace WhiteLightPassDesktop.Core.Device;

using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Storage;

/// <summary>Says how the device is (COM-02).</summary>
public sealed class Device(Access access, IDeviceStorage storage)
{
    /// <summary>INT-01. Only asks; changes nothing.</summary>
    public DeviceStatus GetStatus()
    {
        DeviceData data = storage.ReadDeviceData() ?? DeviceData.Initial;
        AccessState state = access.State;
        return new DeviceStatus(
            state,
            data.ConnectionState,
            RequiresKeyFile: state is AccessState.Locked or AccessState.Open ? false : null,
            HasUnlockChanged: data.UnadoptedProtectionNumber is not null,
            PendingChangeCount: data.PendingChangeIds.Length,
            data.HasClipboardToClear);
    }
}
