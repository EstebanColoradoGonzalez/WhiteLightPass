namespace WhiteLightPassDesktop.Tests.Architecture;

using System;
using System.Collections.Generic;
using System.Linq;
using System.Security.Cryptography;
using System.Text.RegularExpressions;

/// <summary>Says which rules of the architecture a source file breaks. Reads text only.</summary>
internal static partial class DependencyRules
{
    private static readonly string[] _logicFolders =
        ["Device", "Access", "Credentials", "Passwords", "Delivery", "Import", "Sync"];

    /// <summary>"Depende de" of the blueprint, 5.1.</summary>
    private static readonly Dictionary<string, string[]> _allowedFolders = new()
    {
        ["Screens"] = _logicFolders,
        ["Device"] = ["Access", "Delivery", "Sync", "Storage"],
        ["Access"] = ["Passwords", "Cloud", "History", "VaultFile", "Storage"],
        ["Credentials"] = ["Access", "Passwords", "History"],
        ["Passwords"] = [],
        ["Delivery"] = ["Credentials", "Storage"],
        ["Import"] = ["Credentials"],
        ["Sync"] = ["Access", "Passwords", "Cloud", "History", "VaultFile", "Storage"],
        ["Cloud"] = ["VaultFile", "Storage"],
        ["History"] = [],
        ["VaultFile"] = ["History"],
        ["Storage"] = [],
    };

    private static readonly string[] _foldersWithoutOutsideWorld = ["Passwords", "History", "VaultFile"];

    private static readonly string[] _allowedSystemCryptography =
        [nameof(RandomNumberGenerator), nameof(CryptographicOperations), nameof(CryptographicException)];

    private static readonly HashSet<string> _bannedSystemCryptography =
    [
        .. typeof(Aes).Assembly.GetExportedTypes()
            .Where(type => type.Namespace == "System.Security.Cryptography" && !type.IsNested)
            .Select(type => type.Name.Split('`')[0])
            .Except(_allowedSystemCryptography),
    ];

    /// <summary>Checks a file of Core. <paramref name="folder"/> is empty for the files common to all.</summary>
    public static IReadOnlyList<string> CheckCore(string folder, string source)
    {
        string code = WithoutCommentsAndTexts(source);
        IEnumerable<string> allowed = _allowedFolders.TryGetValue(folder, out string[]? folders) ? folders : [];
        List<string> broken = [.. UsedFolders(code)
            .Where(used => used != folder && !allowed.Contains(used))
            .Select(used => $"EST-15: {Name(folder)} uses {used}")];

        AddIf(broken, folder != "Cloud" && Network().IsMatch(code), $"EST-17: {Name(folder)} uses the network");
        AddIf(broken, folder != "Delivery" && Clipboard().IsMatch(code), $"EST-17: {Name(folder)} uses the clipboard");
        AddIf(broken, folder != "Storage" && Disk().IsMatch(code), $"EST-17: {Name(folder)} uses the disk");
        AddIf(
            broken,
            _foldersWithoutOutsideWorld.Contains(folder) && Clock().IsMatch(code),
            $"EST-18: {Name(folder)} uses the clock");
        AddIf(broken, folder != "VaultFile" && Sodium().IsMatch(code), $"EST-31: {Name(folder)} uses libsodium");
        AddCommonRules(broken, Name(folder), code);
        return broken;
    }

    /// <summary>Checks a file of App. Only Composition knows every component.</summary>
    public static IReadOnlyList<string> CheckApp(string folder, string source)
    {
        string code = WithoutCommentsAndTexts(source);
        string[] allowed = ["Screens", .. _logicFolders];
        List<string> broken = [];
        if (folder != "Composition")
        {
            broken.AddRange(UsedFolders(code)
                .Where(used => !allowed.Contains(used))
                .Select(used => $"EST-15: App/{folder} uses {used}"));
            AddIf(broken, Disk().IsMatch(code), $"EST-17: App/{folder} uses the disk");
        }

        AddIf(broken, Network().IsMatch(code), $"EST-17: App/{folder} uses the network");
        AddIf(broken, Clipboard().IsMatch(code), $"EST-17: App/{folder} uses the clipboard");
        AddIf(broken, Sodium().IsMatch(code), $"EST-31: App/{folder} uses libsodium");
        AddCommonRules(broken, $"App/{folder}", code);
        return broken;
    }

    public static bool IsKnownFolder(string folder) => folder.Length == 0 || _allowedFolders.ContainsKey(folder);

    private static void AddCommonRules(List<string> broken, string name, string code)
    {
        AddIf(broken, UsesBannedCryptography(code), $"EST-31: {name} uses cryptography outside libsodium");
        AddIf(broken, InsecureRandom().IsMatch(code), $"EST-44: {name} uses an insecure random source");
        AddIf(broken, Output().IsMatch(code), $"EST-30: {name} writes to a log or the console");
    }

    private static void AddIf(List<string> broken, bool isBroken, string message)
    {
        if (isBroken)
        {
            broken.Add(message);
        }
    }

    // A folder and its main type share their name, so "Access." means the folder in both cases.
    // "Core.Access" is caught too. "x.Access." is a property and is not.
    private static IEnumerable<string> UsedFolders(string code) =>
        FolderUse().Matches(code)
            .Select(match => match.Groups["folder"].Value)
            .Where(_allowedFolders.ContainsKey)
            .Distinct();

    private static bool UsesBannedCryptography(string code) =>
        code.Contains("System.Security.Cryptography", StringComparison.Ordinal)
        && Identifier().Matches(code).Any(match => _bannedSystemCryptography.Contains(match.Value));

    private static string WithoutCommentsAndTexts(string source) => CommentOrText().Replace(source, " \"\" ");

    private static string Name(string folder) => folder.Length == 0 ? "Core" : folder;

    [GeneratedRegex(@"//[^\r\n]*|/\*.*?\*/|""(?:\\.|[^""\\\r\n])*""", RegexOptions.Singleline)]
    private static partial Regex CommentOrText();

    [GeneratedRegex(@"(?:\bCore\.(?<folder>\w+)|(?<![\w.])(?<folder>[A-Z]\w+)\s*\.)")]
    private static partial Regex FolderUse();

    [GeneratedRegex(@"\bSystem\.Net\b|\b(?:HttpClient|Socket|TcpClient|UdpClient|WebSocket|Windows\.Web|Windows\.Networking)\b")]
    private static partial Regex Network();

    [GeneratedRegex(@"\b(?:Clipboard|DataPackage)\b")]
    private static partial Regex Clipboard();

    [GeneratedRegex(@"\bSystem\.IO\b|\bWindows\.Storage\b|\b(?:Registry|IsolatedStorage\w*)\b")]
    private static partial Regex Disk();

    [GeneratedRegex(@"\b(?:DateTime|DateTimeOffset|Stopwatch|TimeProvider|TickCount|TickCount64|Timer)\b")]
    private static partial Regex Clock();

    [GeneratedRegex(@"\b(?:NSec|libsodium)\b")]
    private static partial Regex Sodium();

    [GeneratedRegex(@"(?<!\.)\bRandom\b")]
    private static partial Regex InsecureRandom();

    [GeneratedRegex(@"\b(?:Console|Debug|Trace|EventLog)\s*\.")]
    private static partial Regex Output();

    [GeneratedRegex(@"\b[A-Za-z_]\w*\b")]
    private static partial Regex Identifier();
}
