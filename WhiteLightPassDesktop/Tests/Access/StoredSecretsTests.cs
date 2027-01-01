namespace WhiteLightPassDesktop.Tests.Access;

using System;
using System.IO;
using System.Text;
using System.Threading.Tasks;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.Access;
using WhiteLightPassDesktop.Core.Storage;
using WhiteLightPassDesktop.Tests.Storage;
using WhiteLightPassDesktop.Tests.VaultFile;
using Xunit;

public class StoredSecretsTests
{
    // US-001 QA-16
    [Fact]
    public async Task Given_a_vault_that_was_used_When_searching_what_was_saved_Then_nothing_can_be_read()
    {
        // Given
        using var folder = new TemporaryFolder();
        using (Access creator = NewAccess(folder))
        {
            await creator.CreateAsync(TestVault.PassphraseA, acceptsNoRecovery: true);
            await creator.LockAsync();
        }

        using (Access opener = NewAccess(folder))
        {
            await opener.UnlockAsync(TestVault.PassphraseB);
            Assert.Equal(AccessState.Open, (await opener.UnlockAsync(TestVault.PassphraseA)).Value);
            await opener.LockAsync();
        }

        // When
        string[] files = Directory.GetFiles(folder.Path, "*", SearchOption.AllDirectories);

        // Then
        string[] secrets = [TestVault.PassphraseA, TestVault.PassphraseB, "changes", "CREATE", "padding"];
        Assert.Equal(2, files.Length);
        Assert.All(files, file =>
        {
            byte[] content = File.ReadAllBytes(file);
            Assert.All(secrets, secret =>
            {
                Assert.Equal(-1, content.AsSpan().IndexOf(Encoding.UTF8.GetBytes(secret)));
                Assert.Equal(-1, content.AsSpan().IndexOf(Encoding.Unicode.GetBytes(secret)));
            });
        });
    }

    private static Access NewAccess(TemporaryFolder folder) => new(new FileDeviceStorage(folder.Path), new FakeClock());
}
