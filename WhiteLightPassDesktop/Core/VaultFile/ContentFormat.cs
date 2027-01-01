namespace WhiteLightPassDesktop.Core.VaultFile;

using System;
using System.Buffers;
using System.Collections.Generic;
using System.Collections.Immutable;
using System.Linq;
using System.Runtime.InteropServices;
using System.Text.Encodings.Web;
using System.Text.Json;
using WhiteLightPassDesktop.Core.History;

/// <summary>The history as the JSON of FORMAT.md. Names and values are those of EST-41.</summary>
internal static class ContentFormat
{
    private const string Changes = "changes";
    private const string Padding = "padding";
    private const string Id = "id";
    private const string Type = "type";
    private const string CredentialId = "credentialId";
    private const string GroupId = "groupId";
    private const string Timestamp = "timestamp";
    private const string PreviousChangeIds = "previousChangeIds";
    private const string Values = "values";
    private const string ErasedValues = "erasedValues";
    private const string FieldName = "field";
    private const string Content = "content";
    private const string ChangeId = "changeId";

    private const byte PaddingByte = (byte)'0';

    private static readonly Dictionary<ChangeType, string> _typeNames = new()
    {
        [ChangeType.Create] = "CREATE",
        [ChangeType.Update] = "UPDATE",
        [ChangeType.Delete] = "DELETE",
        [ChangeType.EraseCredential] = "ERASE_CREDENTIAL",
        [ChangeType.EraseValues] = "ERASE_VALUES",
    };

    private static readonly Dictionary<Field, string> _fieldNames = new()
    {
        [Field.Title] = "TITLE",
        [Field.Username] = "USERNAME",
        [Field.Password] = "PASSWORD",
        [Field.Url] = "URL",
        [Field.Notes] = "NOTES",
        [Field.Group] = "GROUP",
        [Field.Name] = "NAME",
    };

    private static readonly Dictionary<string, ChangeType> _types = _typeNames.ToDictionary(x => x.Value, x => x.Key);

    private static readonly Dictionary<string, Field> _fields = _fieldNames.ToDictionary(x => x.Value, x => x.Key);

    private static readonly JsonWriterOptions _writerOptions =
        new() { Encoder = JavaScriptEncoder.UnsafeRelaxedJsonEscaping };

    // What follows the padding: its closing quote and the end of the object.
    private static ReadOnlySpan<byte> Ending => "\"}"u8;

    /// <summary>The JSON with an empty padding.</summary>
    public static ArrayBufferWriter<byte> Write(History history)
    {
        var buffer = new ArrayBufferWriter<byte>();
        using var json = new Utf8JsonWriter(buffer, _writerOptions);
        json.WriteStartObject();
        json.WriteStartArray(Changes);
        foreach (Change change in history.Changes)
        {
            WriteChange(json, change);
        }

        json.WriteEndArray();
        json.WriteString(Padding, string.Empty);
        json.WriteEndObject();
        json.Flush();
        return buffer;
    }

    /// <summary>Copies the JSON into the target, with the padding that fills it.</summary>
    public static void CopyPadded(ReadOnlySpan<byte> json, Span<byte> target)
    {
        ReadOnlySpan<byte> beginning = json[..^Ending.Length];
        beginning.CopyTo(target);
        target[beginning.Length..^Ending.Length].Fill(PaddingByte);
        Ending.CopyTo(target[^Ending.Length..]);
    }

    /// <summary>Reads the JSON, or answers null if it does not have exactly the names and values of EST-41.</summary>
    public static History? Read(ReadOnlyMemory<byte> content)
    {
        try
        {
            using var json = JsonDocument.Parse(content);
            JsonElement[] members = ReadMembers(json.RootElement, Changes, Padding);
            if (!IsPadding(members[1]))
            {
                return null;
            }

            return new History(ReadList(members[0], ReadChange));
        }
        catch (Exception exception) when (exception is JsonException or InvalidOperationException)
        {
            return null;
        }
    }

    private static void WriteChange(Utf8JsonWriter json, Change change)
    {
        json.WriteStartObject();
        json.WriteString(Id, change.Id);
        json.WriteString(Type, _typeNames[change.Type]);
        WriteReference(json, CredentialId, change.CredentialId);
        WriteReference(json, GroupId, change.GroupId);
        json.WriteNumber(Timestamp, change.Timestamp);
        json.WriteStartArray(PreviousChangeIds);
        foreach (Guid id in change.PreviousChangeIds)
        {
            json.WriteStringValue(id);
        }

        json.WriteEndArray();
        json.WriteStartArray(Values);
        foreach (FieldValue value in change.Values)
        {
            json.WriteStartObject();
            json.WriteString(FieldName, _fieldNames[value.Field]);
            json.WriteString(Content, value.Content);
            json.WriteEndObject();
        }

        json.WriteEndArray();
        json.WriteStartArray(ErasedValues);
        foreach (ErasedValue erased in change.ErasedValues)
        {
            json.WriteStartObject();
            json.WriteString(ChangeId, erased.ChangeId);
            json.WriteString(FieldName, _fieldNames[erased.Field]);
            json.WriteEndObject();
        }

        json.WriteEndArray();
        json.WriteEndObject();
    }

    private static void WriteReference(Utf8JsonWriter json, string name, Guid? reference)
    {
        if (reference is null)
        {
            json.WriteNull(name);
            return;
        }

        json.WriteString(name, reference.Value);
    }

    private static Change ReadChange(JsonElement element)
    {
        JsonElement[] members = ReadMembers(
            element, Id, Type, CredentialId, GroupId, Timestamp, PreviousChangeIds, Values, ErasedValues);
        return new Change(
            ReadGuid(members[0]),
            ReadName(members[1], _types),
            ReadReference(members[2]),
            ReadReference(members[3]),
            members[4].TryGetInt64(out long timestamp) ? timestamp : throw new JsonException(),
            ReadList(members[5], ReadGuid),
            ReadList(members[6], ReadValue),
            ReadList(members[7], ReadErasedValue));
    }

    private static FieldValue ReadValue(JsonElement element)
    {
        JsonElement[] members = ReadMembers(element, FieldName, Content);
        return new FieldValue(ReadName(members[0], _fields), ReadText(members[1]));
    }

    private static ErasedValue ReadErasedValue(JsonElement element)
    {
        JsonElement[] members = ReadMembers(element, ChangeId, FieldName);
        return new ErasedValue(ReadGuid(members[0]), ReadName(members[1], _fields));
    }

    /// <summary>The values of an object that has these names once each, and no others.</summary>
    private static JsonElement[] ReadMembers(JsonElement element, params ReadOnlySpan<string> names)
    {
        var members = new JsonElement[names.Length];
        int count = 0;
        foreach (JsonProperty property in element.EnumerateObject())
        {
            int index = names.IndexOf(property.Name);
            if (index < 0 || members[index].ValueKind != JsonValueKind.Undefined)
            {
                throw new JsonException();
            }

            members[index] = property.Value;
            count++;
        }

        return count == names.Length ? members : throw new JsonException();
    }

    private static ImmutableArray<T> ReadList<T>(JsonElement element, Func<JsonElement, T> read) =>
        [.. element.EnumerateArray().Select(read)];

    private static Guid? ReadReference(JsonElement element) =>
        element.ValueKind == JsonValueKind.Null ? null : ReadGuid(element);

    private static Guid ReadGuid(JsonElement element)
    {
        string text = ReadText(element);
        bool isCanonical = Guid.TryParseExact(text, "D", out Guid id) && id.ToString("D") == text;
        return isCanonical ? id : throw new JsonException();
    }

    private static T ReadName<T>(JsonElement element, Dictionary<string, T> names) =>
        names.TryGetValue(ReadText(element), out T? value) ? value : throw new JsonException();

    private static string ReadText(JsonElement element) => element.GetString() ?? throw new JsonException();

    private static bool IsPadding(JsonElement element) =>
        element.ValueKind == JsonValueKind.String
        && !JsonMarshal.GetRawUtf8Value(element)[1..^1].ContainsAnyExcept(PaddingByte);
}
