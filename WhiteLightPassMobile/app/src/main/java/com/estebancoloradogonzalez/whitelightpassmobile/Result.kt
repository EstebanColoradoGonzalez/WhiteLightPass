package com.estebancoloradogonzalez.whitelightpassmobile

/** The outcome of an operation that can fail: its output, or an error of the contract. */
sealed interface Result<out T> {
    data class Success<out T>(
        val value: T,
    ) : Result<T>

    data class Failure(
        val error: ContractError,
    ) : Result<Nothing> {
        constructor(code: ErrorCode, vararg details: String) : this(ContractError(code, details.toList()))
    }
}

/** An error of the contract (4.1). Never includes a secret. */
data class ContractError(
    val code: ErrorCode,
    val details: List<String>,
) {
    val message: String get() = ErrorMessages.of(code)

    /** The message followed by its details, for the errors that are shown whole. */
    val fullMessage: String get() = (listOf(message) + details).joinToString(" ")
}
