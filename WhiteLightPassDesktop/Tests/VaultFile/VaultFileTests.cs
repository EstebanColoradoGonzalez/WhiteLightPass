namespace WhiteLightPassDesktop.Tests.VaultFile;

using System;
using System.Collections.Immutable;
using System.Linq;
using System.Text;
using WhiteLightPassDesktop.Core;
using WhiteLightPassDesktop.Core.History;
using WhiteLightPassDesktop.Core.VaultFile;
using Xunit;

public class VaultFileTests
{
    private const int OneMebibyte = 1_048_576;
    private const string ChangeId = "3f0c2a51-7c1e-4d6b-9a37-5b1d2e8f4c60";

    private const string ValidChange =
        $$"""{"id":"{{ChangeId}}","type":"CREATE","credentialId":"{{ChangeId}}","groupId":null,"timestamp":1,"previousChangeIds":[],"values":[{"field":"TITLE","content":"x"}],"erasedValues":[]}""";

    // US-001 QA-17
    [Theory]
    [InlineData("a")]
    [InlineData(TestVault.PassphraseA)]
    public void Given_an_empty_vault_When_writing_it_Then_it_takes_exactly_one_mebibyte(string passphrase)
    {
        // Given, When
        byte[] copy = TestVault.Copy(passphrase);

        // Then
        Assert.Equal(OneMebibyte, copy.Length);
    }

    // US-001 QA-17
    [Theory]
    [InlineData(0, OneMebibyte)]
    [InlineData(1, 2 * OneMebibyte)]
    public void Given_a_history_at_the_limit_of_a_step_When_writing_it_Then_it_only_grows_if_it_does_not_fit(
        int extraCharacters, int expectedSize)
    {
        // Given
        int fixedSize = 133 + 48 + Encoding.UTF8.GetByteCount($$"""{"changes":[{{ValidChange}}],"padding":""}""") - 1;
        History history = HistoryWith(new string('x', OneMebibyte - fixedSize + extraCharacters));

        // When
        byte[] copy = TestVault.Copy(history: history);

        // Then
        Assert.Equal(expectedSize, copy.Length);
        using OpenedVault vault = VaultFile.Open(copy, TestVault.PassphraseA).Value;
        Assert.Equal(history.Changes[0].Values[0], vault.History.Changes[0].Values[0]);
    }

    // US-001 QA-14
    [Theory]
    [InlineData(TestVault.PassphraseA, TestVault.PassphraseAWithSeparateAccent)]
    [InlineData(TestVault.PassphraseAWithSeparateAccent, TestVault.PassphraseA)]
    public void Given_a_copy_When_the_accent_is_written_in_another_way_Then_it_opens(string creates, string opens)
    {
        // Given
        byte[] copy = TestVault.Copy(creates);

        // When
        Result<OpenedVault> result = VaultFile.Open(copy, opens);

        // Then
        Assert.True(result.IsSuccess);
        result.Value.Dispose();
    }

    [Fact]
    public void Given_a_passphrase_with_half_a_character_When_deriving_the_key_Then_it_counts_as_U_FFFD()
    {
        // Given, When
        using VaultKey broken = TestVault.Key("a\uD83Db");
        using VaultKey replaced = TestVault.Key("a\uFFFDb");

        // Then
        Assert.Equal(replaced.KeyCheck, broken.KeyCheck);
    }

    [Theory]
    [InlineData(VaultKey.MinKeyPasses)]
    [InlineData(VaultKey.MaxKeyPasses)]
    public void Given_a_header_with_passes_at_the_limit_When_inspecting_it_Then_it_is_valid(int keyPasses)
    {
        // Given
        using VaultKey key = TestVault.Key();
        byte[] copy = VaultFile.Write(TestVault.Header(key, keyPasses), key, History.Empty);

        // When
        Result<VaultHeader> result = VaultFile.Inspect(copy);

        // Then
        Assert.Equal(keyPasses, result.Value.KeyPasses);
    }

    [Theory]
    [InlineData(0)]
    [InlineData(100)]
    [InlineData(OneMebibyte - 1)]
    [InlineData(OneMebibyte + 1)]
    [InlineData(3 * OneMebibyte)]
    [InlineData(OneMebibyte / 2)]
    public void Given_a_file_of_another_size_When_inspecting_it_Then_it_is_tampered(int size)
    {
        // Given
        byte[] copy = TestVault.Copy();
        Array.Resize(ref copy, size);

        // When
        Result<VaultHeader> result = VaultFile.Inspect(copy);

        // Then
        Assert.Equal(ErrorCode.TamperedCopy, result.Error?.Code);
    }

    [Theory]
    [InlineData("""{"changes":[],"padding":"01"}""")]
    [InlineData("""{"changes":[],"padding":0}""")]
    [InlineData("""{"changes":[]}""")]
    [InlineData("""{"changes":[],"padding":"","other":1}""")]
    [InlineData("""{"changes":[],"changes":[],"padding":""}""")]
    [InlineData("""{"changes":null,"padding":""}""")]
    [InlineData("""[]""")]
    [InlineData("""{"changes":[""")]
    public void Given_content_that_is_not_the_one_of_the_format_When_reading_it_Then_it_is_rejected(string json)
    {
        // Given, When
        History? history = ContentFormat.Read(Encoding.UTF8.GetBytes(json));

        // Then
        Assert.Null(history);
    }

    [Theory]
    [InlineData("\"type\":\"CREATE\"", "\"type\":\"create\"")]
    [InlineData("\"type\":\"CREATE\"", "\"kind\":\"CREATE\"")]
    [InlineData("\"field\":\"TITLE\"", "\"field\":\"Title\"")]
    [InlineData("\"content\":\"x\"", "\"content\":null")]
    [InlineData("\"timestamp\":1", "\"timestamp\":\"1\"")]
    [InlineData("\"timestamp\":1", "\"timestamp\":1.5")]
    [InlineData("\"groupId\":null,", "")]
    [InlineData("\"groupId\":null", "\"groupId\":\"\"")]
    [InlineData("\"id\":\"3f0c", "\"id\":\"3F0C")]
    public void Given_a_change_with_another_name_or_value_When_reading_it_Then_it_is_rejected(string valid, string broken)
    {
        // Given
        string json = $$"""{"changes":[{{ValidChange}}],"padding":"00"}""";

        // When
        History? history = ContentFormat.Read(Encoding.UTF8.GetBytes(json.Replace(valid, broken, StringComparison.Ordinal)));

        // Then
        Assert.NotNull(ContentFormat.Read(Encoding.UTF8.GetBytes(json)));
        Assert.Null(history);
    }

    // EST-30
    [Fact]
    public void Given_types_that_hold_secrets_When_they_become_text_Then_the_secret_is_not_shown()
    {
        // Given
        const string secret = "secreto-inventado";
        History history = HistoryWith(secret);
        using VaultKey key = TestVault.Key();
        using var vault = new OpenedVault(TestVault.Header(key), key, history);
        object[] holders =
            [history, history.Changes[0], history.Changes[0].Values[0], key, vault, Result.Success(history)];

        // When
        string text = string.Join('\n', holders.Select(holder => holder.ToString()));

        // Then
        Assert.DoesNotContain(secret, text, StringComparison.Ordinal);
    }

    private static History HistoryWith(string title)
    {
        var id = new Guid(ChangeId);
        ImmutableArray<FieldValue> values = [new FieldValue(Field.Title, title)];
        return new History([new Change(id, ChangeType.Create, id, null, 1, [], values, [])]);
    }
}
