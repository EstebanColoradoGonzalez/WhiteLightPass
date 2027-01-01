namespace WhiteLightPassDesktop.Tests.VaultFile;

using System;
using System.Collections.Generic;
using System.Collections.Immutable;
using System.Linq;
using System.Text;
using System.Text.Json;
using NSec.Cryptography;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.VaultFile;
using Xunit;

/// <summary>Goes through every folder of shared-test-cases/vault-file (EST-36).</summary>
public class SharedVaultCasesTests
{
    private const int ContentEndSize = 48;
    private const int TagSize = 16;
    private const int FirstPreviousFileIdPosition = 133;

    public static TheoryData<string> Cases => [.. SharedVaultCase.Names];

    // US-001 QA-20
    [Fact]
    public void Given_the_shared_folder_When_listing_it_Then_the_case_with_every_name_is_there()
    {
        // Given, When
        IReadOnlyList<string> names = SharedVaultCase.Names;

        // Then
        Assert.Contains("all-names", names);
    }

    // US-001 QA-14, QA-20
    [Theory]
    [MemberData(nameof(Cases))]
    public void Given_a_shared_copy_When_opening_it_with_its_passphrases_Then_it_has_the_expected_data(string name)
    {
        // Given
        SharedVaultCase shared = SharedVaultCase.Load(name);

        Assert.All(shared.OpensWith, passphrase =>
        {
            // When
            using OpenedVault vault = VaultFile.Open(shared.Copy, passphrase).Value;

            // Then
            AssertHeader(shared.Header, vault.Header);
            AssertSameJson(shared.Changes, ContentOf(shared.Copy, vault, passphrase).GetProperty("changes"));
        });
    }

    // US-001 QA-08, QA-20
    [Theory]
    [MemberData(nameof(Cases))]
    public void Given_a_shared_copy_When_opening_it_with_other_passphrases_Then_they_are_incorrect(string name)
    {
        // Given
        SharedVaultCase shared = SharedVaultCase.Load(name);

        Assert.All(shared.DoesNotOpenWith, passphrase =>
        {
            // When
            Result<OpenedVault> result = VaultFile.Open(shared.Copy, passphrase);

            // Then
            Assert.Equal(ErrorCode.IncorrectUnlock, result.Error?.Code);
        });
    }

    // EST-41
    [Theory]
    [MemberData(nameof(Cases))]
    public void Given_a_shared_copy_When_writing_it_again_Then_it_has_the_same_names_and_values(string name)
    {
        // Given
        SharedVaultCase shared = SharedVaultCase.Load(name);
        string passphrase = shared.OpensWith[0];
        using OpenedVault vault = VaultFile.Open(shared.Copy, passphrase).Value;

        // When
        byte[] written = VaultFile.Write(vault.Header, vault.Key, vault.History);

        // Then
        int headerSize = HeaderSize(vault.Header);
        Assert.Equal(shared.Copy.Length, written.Length);
        Assert.Equal(shared.Copy[..headerSize], written[..headerSize]);
        JsonElement content = ContentOf(written, vault, passphrase);
        Assert.Equal(["changes", "padding"], content.EnumerateObject().Select(member => member.Name));
        AssertSameJson(shared.Changes, content.GetProperty("changes"));
    }

    // US-001 QA-15
    [Theory]
    [MemberData(nameof(Cases))]
    public void Given_an_altered_shared_copy_When_opening_it_Then_it_gives_the_expected_result(string name)
    {
        // Given
        SharedVaultCase shared = SharedVaultCase.Load(name);

        Assert.All(shared.Alterations, alteration =>
        {
            byte[] altered = TestVault.Alter(
                shared.Copy, alteration.Position, alteration.Value, alteration.RecalculateChecksum);

            // When
            Result<OpenedVault> result = VaultFile.Open(altered, shared.OpensWith[0]);

            // Then
            Assert.Equal($"{alteration.Name}: {alteration.Expected}", $"{alteration.Name}: {NameOf(result)}");
        });
    }

    private static string NameOf(Result<OpenedVault> result) => result.Error switch
    {
        null => "OPEN",
        { Code: ErrorCode.TamperedCopy } => "TAMPERED",
        { Code: ErrorCode.IncorrectUnlock } => "WRONG_PASSPHRASE",
        { Code: ErrorCode.StateNotAllowed } error when error.Details.SequenceEqual([ErrorMessages.NewerAppNeeded]) =>
            "NEEDS_NEWER_APP",
        _ => result.Error.ToString(),
    };

    private static void AssertHeader(JsonElement expected, VaultHeader header)
    {
        Assert.Equal(expected.GetProperty("vaultId").GetString(), header.VaultId.ToString());
        Assert.Equal(expected.GetProperty("requiresKeyFile").GetBoolean(), header.RequiresKeyFile);
        Assert.Equal(expected.GetProperty("protectionLevel").GetUInt32(), header.ProtectionLevel);
        Assert.Equal(expected.GetProperty("protectionId").GetString(), header.ProtectionId.ToString());
        Assert.Equal(expected.GetProperty("protectionNumber").GetUInt32(), header.ProtectionNumber);
        Assert.Equal(expected.GetProperty("replacedProtectionNumber").GetUInt32(), header.ReplacedProtectionNumber);
        Assert.Equal(expected.GetProperty("keySalt").GetString(), Hex(header.KeySalt));
        Assert.Equal(expected.GetProperty("keyPasses").GetInt32(), header.KeyPasses);
        Assert.Equal(expected.GetProperty("keyCheck").GetString(), Hex(header.KeyCheck));
        Assert.Equal(expected.GetProperty("nonce").GetString(), Hex(header.Nonce));
        Assert.Equal(
            expected.GetProperty("previousFileIds").EnumerateArray().Select(id => id.GetString()),
            header.PreviousFileIds);
    }

    private static string Hex(ImmutableArray<byte> bytes) => Convert.ToHexStringLower(bytes.AsSpan());

    // Decrypts on its own, so the names are compared as they are in the copy and not as Core reads them.
    private static JsonElement ContentOf(byte[] copy, OpenedVault vault, string passphrase)
    {
        var argon2 = PasswordBasedKeyDerivationAlgorithm.Argon2id(new Argon2Parameters
        {
            DegreeOfParallelism = 1,
            MemorySize = 65_536,
            NumberOfPasses = vault.Header.KeyPasses,
        });
        using Key accessKey = argon2.DeriveKey(
            Encoding.UTF8.GetBytes(passphrase.Normalize()), vault.Header.KeySalt.AsSpan(), MacAlgorithm.Blake2b_256);
        using var key = Key.Import(
            AeadAlgorithm.XChaCha20Poly1305,
            MacAlgorithm.Blake2b_256.Mac(accessKey, "WhiteLightPass/v1/encryption-key"u8),
            KeyBlobFormat.RawSymmetricKey);
        int headerSize = HeaderSize(vault.Header);
        byte[] content = new byte[copy.Length - headerSize - ContentEndSize];
        Assert.True(AeadAlgorithm.XChaCha20Poly1305.Decrypt(
            key,
            vault.Header.Nonce.AsSpan(),
            copy.AsSpan(..headerSize),
            copy.AsSpan(headerSize..^(ContentEndSize - TagSize)),
            content));
        return JsonDocument.Parse(content).RootElement;
    }

    private static int HeaderSize(VaultHeader header) =>
        FirstPreviousFileIdPosition + header.PreviousFileIds.Sum(id => 2 + Encoding.UTF8.GetByteCount(id));

    // Compares the order of the names too: FORMAT.md fixes it when writing.
    private static void AssertSameJson(JsonElement expected, JsonElement actual) =>
        Assert.Equal(JsonSerializer.Serialize(expected), JsonSerializer.Serialize(actual));
}
