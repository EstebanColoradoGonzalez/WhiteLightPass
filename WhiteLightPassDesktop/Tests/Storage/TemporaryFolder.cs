namespace WhiteLightPassDesktop.Tests.Storage;

using System;
using System.IO;

/// <summary>A folder for one test, deleted when it ends.</summary>
internal sealed class TemporaryFolder : IDisposable
{
    private readonly string _root = Directory.CreateTempSubdirectory("wlp-tests-").FullName;

    /// <summary>The folder of the application. It does not exist until something is saved, as in a new device.</summary>
    public string Path => System.IO.Path.Combine(_root, "WhiteLightPass");

    public string VaultPath => System.IO.Path.Combine(Path, "vault.wlp");

    public string DevicePath => System.IO.Path.Combine(Path, "device.json");

    public void Dispose() => Directory.Delete(_root, recursive: true);
}
