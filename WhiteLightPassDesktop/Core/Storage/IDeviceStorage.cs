namespace WhiteLightPassDesktop.Core.Storage;

/// <summary>What stays in the device: the encrypted copy and the device data. Each write is whole or nothing.</summary>
public interface IDeviceStorage
{
    /// <summary>Says if there is a copy. Fails if the device does not let it be known.</summary>
    Result<bool> HasVaultCopy();

    Result<byte[]> ReadVaultCopy();

    Result WriteVaultCopy(byte[] copy);

    /// <summary>Reads the device data, or answers null if there are none or they are not understood.</summary>
    DeviceData? ReadDeviceData();

    Result WriteDeviceData(DeviceData data);

    Result DeleteDeviceData();
}
