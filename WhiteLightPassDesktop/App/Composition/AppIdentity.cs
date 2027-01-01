namespace WhiteLightPassDesktop.App.Composition;

#if DEBUG
using System;
using System.Linq;
#endif

/// <summary>
/// Names the data folder and the single window of this build, so that development never uses the real vault.
/// </summary>
internal static class AppIdentity
{
#if DEBUG
    // Only letters and digits are accepted, so it can never name another folder. Release does not have it.
    private const string SuffixVariable = "WLP_DEBUG_SUFFIX";

    public static string Name { get; } = "WhiteLightPass Debug" + ReadSuffix();

    private static string ReadSuffix()
    {
        string? suffix = Environment.GetEnvironmentVariable(SuffixVariable);
        if (string.IsNullOrEmpty(suffix))
        {
            return string.Empty;
        }

        return suffix.All(char.IsAsciiLetterOrDigit)
            ? " " + suffix
            : throw new InvalidOperationException($"{SuffixVariable} only admits letters and digits.");
    }
#else
    public static string Name => "WhiteLightPass";
#endif
}
