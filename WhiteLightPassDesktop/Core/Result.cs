namespace WhiteLightPassDesktop.Core;

using System;
using System.Collections.Generic;
using System.Diagnostics.CodeAnalysis;

/// <summary>The outcome of an operation that can fail: it worked, or an error of the contract.</summary>
public class Result
{
    private protected Result(ContractError? error) => Error = error;

    public ContractError? Error { get; }

    [MemberNotNullWhen(false, nameof(Error))]
    public bool IsSuccess => Error is null;

    public static Result Success() => new(error: null);

    public static Result<T> Success<T>(T value) => new(value);

    public static Result Failure(ContractError error) => new(error);

    public static Result<T> Failure<T>(ContractError error) => new(error);

    public static Result<T> Failure<T>(ErrorCode code, params string[] details) => new(new ContractError(code, details));
}

/// <summary>A <see cref="Result"/> that carries the output of the operation.</summary>
public sealed class Result<T> : Result
{
    private readonly T? _value;

    internal Result(T value)
        : base(error: null) => _value = value;

    internal Result(ContractError error)
        : base(error)
    {
    }

    public T Value => IsSuccess ? _value! : throw new InvalidOperationException($"The result is {Error.Code}.");
}

/// <summary>An error of the contract (4.1). Never includes a secret.</summary>
public sealed record ContractError(ErrorCode Code, IReadOnlyList<string> Details)
{
    public string Message => ErrorMessages.For(Code);

    /// <summary>The message followed by its details, for the errors that are shown whole.</summary>
    public string FullMessage => string.Join(' ', [Message, .. Details]);
}
