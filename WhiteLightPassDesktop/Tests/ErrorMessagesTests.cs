namespace WhiteLightPassDesktop.Tests;

using System;
using WhiteLightPassDesktop.Core;
using Xunit;

public class ErrorMessagesTests
{
    [Theory]
    [InlineData(ErrorCode.InvalidData, "Revisa los datos marcados.")]
    [InlineData(ErrorCode.MissingConfirmation, "Falta aceptar las advertencias.")]
    [InlineData(ErrorCode.IncorrectUnlock, "La frase maestra no es correcta. Vuelve a intentarlo.")]
    [InlineData(ErrorCode.TamperedCopy, "La copia de la bóveda está alterada o dañada. No se puede abrir y no se ha modificado.")]
    [InlineData(ErrorCode.NotSaved, "La bóveda no se guardó en este dispositivo. Puede que falte espacio: libéralo y vuelve a intentarlo.")]
    [InlineData(ErrorCode.VaultAlreadyExists, "Ya hay una bóveda en este dispositivo.")]
    [InlineData(ErrorCode.StateNotAllowed, "Esta acción no se puede hacer ahora.")]
    public void Given_an_error_When_asking_its_message_Then_it_is_the_agreed_one(ErrorCode code, string expected)
    {
        // Given, When
        string message = ErrorMessages.For(code);

        // Then
        Assert.Equal(expected, message);
    }

    [Fact]
    public void Given_every_error_When_asking_its_message_Then_none_is_missing()
    {
        // Given, When, Then
        Assert.All(Enum.GetValues<ErrorCode>(), code => Assert.NotEmpty(ErrorMessages.For(code)));
    }

    [Fact]
    public void Given_the_details_When_reading_them_Then_they_are_the_agreed_ones()
    {
        // Given, When, Then
        Assert.Equal("Falta la frase maestra", ErrorMessages.PassphraseMissing);
        Assert.Equal(
            "El dispositivo no tiene memoria suficiente. Cierra otras aplicaciones y vuelve a intentarlo.",
            ErrorMessages.NotEnoughMemory);
    }
}
