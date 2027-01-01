namespace WhiteLightPassDesktop.Tests.Architecture;

using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using Xunit;

public class DependencyTests
{
    // US-001 QA-18: no component that is already built uses the network.
    [Fact]
    public void Given_the_code_of_Core_When_reading_its_imports_Then_every_folder_uses_only_what_it_may()
    {
        // Given
        string core = Path.Combine(SourceTree.Desktop, "Core");

        // When
        List<string> broken = [.. SourceFiles(core).SelectMany(file =>
            DependencyRules.CheckCore(FolderOf(core, file), File.ReadAllText(file)))];

        // Then
        Assert.Empty(broken);
    }

    [Fact]
    public void Given_the_code_of_App_When_reading_its_imports_Then_only_Composition_knows_every_component()
    {
        // Given
        string app = Path.Combine(SourceTree.Desktop, "App");

        // When
        List<string> broken = [.. SourceFiles(app).SelectMany(file =>
            DependencyRules.CheckApp(FolderOf(app, file), File.ReadAllText(file)))];

        // Then
        Assert.Empty(broken);
    }

    [Fact]
    public void Given_the_folders_of_Core_When_listing_them_Then_each_one_is_a_component_of_the_blueprint()
    {
        // Given
        string core = Path.Combine(SourceTree.Desktop, "Core");

        // When
        IEnumerable<string> unknown = SourceFiles(core).Select(file => FolderOf(core, file))
            .Where(folder => !DependencyRules.IsKnownFolder(folder));

        // Then
        Assert.Empty(unknown);
    }

    [Fact]
    public void Given_the_project_Core_When_reading_its_references_Then_it_does_not_know_the_screens_of_WinUI()
    {
        // Given
        string project = Path.Combine(SourceTree.Desktop, "Core", "Core.csproj");

        // When
        string content = File.ReadAllText(project);

        // Then
        Assert.DoesNotContain("ProjectReference", content, StringComparison.Ordinal);
        Assert.DoesNotContain("WindowsAppSDK", content, StringComparison.Ordinal);
        Assert.DoesNotContain("-windows", content, StringComparison.Ordinal);
    }

    [Theory]
    [InlineData("History", "using WhiteLightPassDesktop.Core.Storage;", "EST-15")]
    [InlineData("Screens", "using WhiteLightPassDesktop.Core.VaultFile;", "EST-15")]
    [InlineData("Screens", "var x = VaultFile.VaultFile.Inspect(bytes);", "EST-15")]
    [InlineData("Access", "using System.Net.Http;", "EST-17")]
    [InlineData("Access", "using System.IO;", "EST-17")]
    [InlineData("Screens", "Clipboard.SetContent(data);", "EST-17")]
    [InlineData("VaultFile", "var now = DateTime.UtcNow;", "EST-18")]
    [InlineData("History", "private readonly TimeProvider _clock;", "EST-18")]
    [InlineData("Access", "using NSec.Cryptography;", "EST-31")]
    [InlineData("VaultFile", "using System.Security.Cryptography; var x = SHA256.HashData(y);", "EST-31")]
    [InlineData("Access", "var x = new Random();", "EST-44")]
    [InlineData("Access", "Console.WriteLine(x);", "EST-30")]
    public void Given_a_forbidden_use_When_checking_it_Then_its_rule_is_reported(string folder, string code, string rule)
    {
        // Given, When
        IReadOnlyList<string> broken = DependencyRules.CheckCore(folder, code);

        // Then
        Assert.Contains(broken, message => message.StartsWith(rule, StringComparison.Ordinal));
    }

    [Theory]
    [InlineData("Access", "using WhiteLightPassDesktop.Core.VaultFile;")]
    [InlineData("VaultFile", "using NSec.Cryptography;")]
    [InlineData("Storage", "using System.IO;")]
    [InlineData("Access", "using System.Security.Cryptography; RandomNumberGenerator.Fill(salt);")]
    [InlineData("History", "// Storage.Write is not used here")]
    public void Given_an_allowed_use_When_checking_it_Then_nothing_is_reported(string folder, string code)
    {
        // Given, When
        IReadOnlyList<string> broken = DependencyRules.CheckCore(folder, code);

        // Then
        Assert.Empty(broken);
    }

    private static IEnumerable<string> SourceFiles(string project) =>
        Directory.EnumerateFiles(project, "*.cs", SearchOption.AllDirectories)
            .Where(file => !IsGenerated(Path.GetRelativePath(project, file)));

    private static bool IsGenerated(string relativePath) =>
        relativePath.StartsWith("bin", StringComparison.Ordinal) || relativePath.StartsWith("obj", StringComparison.Ordinal);

    private static string FolderOf(string project, string file)
    {
        string relative = Path.GetRelativePath(project, file);
        int separator = relative.IndexOf(Path.DirectorySeparatorChar, StringComparison.Ordinal);
        return separator < 0 ? string.Empty : relative[..separator];
    }
}
