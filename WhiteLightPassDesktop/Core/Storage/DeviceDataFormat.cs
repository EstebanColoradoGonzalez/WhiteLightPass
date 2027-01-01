namespace WhiteLightPassDesktop.Core.Storage;

using System;
using System.Buffers;
using System.Collections.Generic;
using System.Linq;
using System.Text.Json;

/// <summary>The device data as JSON. Names and values are those of EST-42.</summary>
internal static class DeviceDataFormat
{
    private const string AccessStateName = "accessState";
    private const string ConnectionStateName = "connectionState";
    private const string LockMinutes = "lockMinutes";
    private const string ClearSeconds = "clearSeconds";
    private const string HasClipboardToClear = "hasClipboardToClear";
    private const string ConfirmedProtectionId = "confirmedProtectionId";
    private const string ConfirmedProtectionNumber = "confirmedProtectionNumber";
    private const string UnadoptedProtectionNumber = "unadoptedProtectionNumber";
    private const string PendingChangeIds = "pendingChangeIds";

    private static readonly Dictionary<AccessState, string> _accessStates = new()
    {
        [AccessState.NoVault] = "NO_VAULT",
        [AccessState.Locked] = "LOCKED",
        [AccessState.Open] = "OPEN",
        [AccessState.TamperedCopy] = "TAMPERED_COPY",
        [AccessState.Removing] = "REMOVING",
    };

    private static readonly Dictionary<ConnectionState, string> _connectionStates = new()
    {
        [ConnectionState.Disconnected] = "DISCONNECTED",
        [ConnectionState.Connected] = "CONNECTED",
        [ConnectionState.AwaitingProtection] = "AWAITING_PROTECTION",
        [ConnectionState.CloudTampered] = "CLOUD_TAMPERED",
        [ConnectionState.CloudCopyMissing] = "CLOUD_COPY_MISSING",
    };

    private static readonly JsonWriterOptions _writerOptions = new() { Indented = true };

    public static byte[] Write(DeviceData data)
    {
        // An open vault is saved as locked: after a sudden end, it is (domain model, 2.5).
        AccessState saved = data.AccessState == AccessState.Open ? AccessState.Locked : data.AccessState;
        var buffer = new ArrayBufferWriter<byte>();
        using var json = new Utf8JsonWriter(buffer, _writerOptions);
        json.WriteStartObject();
        json.WriteString(AccessStateName, _accessStates[saved]);
        json.WriteString(ConnectionStateName, _connectionStates[data.ConnectionState]);
        json.WriteNumber(LockMinutes, data.LockMinutes);
        json.WriteNumber(ClearSeconds, data.ClearSeconds);
        json.WriteBoolean(HasClipboardToClear, data.HasClipboardToClear);
        WriteOptional(json, ConfirmedProtectionId, data.ConfirmedProtectionId, json.WriteStringValue);
        WriteOptional(json, ConfirmedProtectionNumber, data.ConfirmedProtectionNumber, json.WriteNumberValue);
        WriteOptional(json, UnadoptedProtectionNumber, data.UnadoptedProtectionNumber, json.WriteNumberValue);
        json.WriteStartArray(PendingChangeIds);
        foreach (Guid id in data.PendingChangeIds)
        {
            json.WriteStringValue(id);
        }

        json.WriteEndArray();
        json.WriteEndObject();
        json.Flush();
        return buffer.WrittenSpan.ToArray();
    }

    /// <summary>Reads the data, or answers null if they are not understood.</summary>
    public static DeviceData? Read(ReadOnlyMemory<byte> bytes)
    {
        try
        {
            using var json = JsonDocument.Parse(bytes);
            JsonElement root = json.RootElement;
            return new DeviceData
            {
                AccessState = ReadState(root.GetProperty(AccessStateName), _accessStates),
                ConnectionState = ReadState(root.GetProperty(ConnectionStateName), _connectionStates),
                LockMinutes = ReadWithin(root.GetProperty(LockMinutes), 1, 30),
                ClearSeconds = ReadWithin(root.GetProperty(ClearSeconds), 10, 60),
                HasClipboardToClear = root.GetProperty(HasClipboardToClear).GetBoolean(),
                ConfirmedProtectionId = ReadOptional(root.GetProperty(ConfirmedProtectionId), x => x.GetGuid()),
                ConfirmedProtectionNumber = ReadOptional(root.GetProperty(ConfirmedProtectionNumber), x => x.GetUInt32()),
                UnadoptedProtectionNumber = ReadOptional(root.GetProperty(UnadoptedProtectionNumber), x => x.GetUInt32()),
                PendingChangeIds = [.. root.GetProperty(PendingChangeIds).EnumerateArray().Select(id => id.GetGuid())],
            };
        }
        catch (Exception exception) when (
            exception is JsonException or InvalidOperationException or KeyNotFoundException or FormatException)
        {
            return null;
        }
    }

    private static void WriteOptional<T>(Utf8JsonWriter json, string name, T? value, Action<T> write)
        where T : struct
    {
        json.WritePropertyName(name);
        if (value is null)
        {
            json.WriteNullValue();
            return;
        }

        write(value.Value);
    }

    private static T? ReadOptional<T>(JsonElement element, Func<JsonElement, T> read)
        where T : struct =>
        element.ValueKind == JsonValueKind.Null ? null : read(element);

    private static T ReadState<T>(JsonElement element, Dictionary<T, string> names)
        where T : struct
    {
        string? name = element.GetString();
        return names.Where(pair => pair.Value == name).Select(pair => (T?)pair.Key).FirstOrDefault()
            ?? throw new JsonException();
    }

    private static int ReadWithin(JsonElement element, int minimum, int maximum)
    {
        int value = element.GetInt32();
        return value >= minimum && value <= maximum ? value : throw new JsonException();
    }
}
