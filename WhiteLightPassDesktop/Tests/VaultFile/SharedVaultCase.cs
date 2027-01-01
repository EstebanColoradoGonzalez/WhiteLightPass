namespace WhiteLightPassDesktop.Tests.VaultFile;

using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Text.Json;

/// <summary>A folder of shared-test-cases/vault-file. FORMAT.md explains its files.</summary>
internal sealed class SharedVaultCase
{
    private readonly JsonElement _case;

    private SharedVaultCase(string name)
    {
        string folder = Path.Combine(SourceTree.SharedVaultCases, name);
        Copy = File.ReadAllBytes(Path.Combine(folder, "vault.wlp"));
        _case = JsonDocument.Parse(File.ReadAllText(Path.Combine(folder, "case.json"))).RootElement;
    }

    public static IReadOnlyList<string> Names =>
        [.. Directory.EnumerateDirectories(SourceTree.SharedVaultCases).Select(folder => Path.GetFileName(folder))];

    public byte[] Copy { get; }

    public IReadOnlyList<string> OpensWith => Texts("opensWith");

    public IReadOnlyList<string> DoesNotOpenWith => Texts("doesNotOpenWith");

    public JsonElement Header => _case.GetProperty("header");

    public JsonElement Changes => _case.GetProperty("changes");

    public IReadOnlyList<Alteration> Alterations =>
        [.. _case.GetProperty("alterations").EnumerateArray().Select(Alteration.Read)];

    public static SharedVaultCase Load(string name) => new(name);

    private string[] Texts(string name) =>
        [.. _case.GetProperty(name).EnumerateArray().Select(text => text.GetString()!)];

    internal sealed record Alteration(string Name, int Position, byte[] Value, bool RecalculateChecksum, string Expected)
    {
        public static Alteration Read(JsonElement element) => new(
            element.GetProperty("name").GetString()!,
            element.GetProperty("position").GetInt32(),
            Convert.FromHexString(element.GetProperty("value").GetString()!),
            element.GetProperty("recalculateChecksum").GetBoolean(),
            element.GetProperty("expected").GetString()!);
    }
}
