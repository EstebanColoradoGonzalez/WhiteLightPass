namespace WhiteLightPassDesktop.Tests;

using System.IO;
using System.Runtime.CompilerServices;

/// <summary>Finds folders of the repository from the place where the tests were compiled.</summary>
internal static class SourceTree
{
    public static string Desktop { get; } = Path.GetDirectoryName(Path.GetDirectoryName(ThisFile()))!;

    public static string SharedVaultCases { get; } =
        Path.Combine(Path.GetDirectoryName(Desktop)!, "shared-test-cases", "vault-file");

    private static string ThisFile([CallerFilePath] string path = "") => path;
}
