package com.estebancoloradogonzalez.whitelightpassmobile

/** The value of a result that must have worked. */
fun <T> Result<T>.value(): T = (this as? Result.Success)?.value ?: throw AssertionError("It failed: $this")

/** The error of a result, or null if it worked. */
fun Result<*>.error(): ContractError? = (this as? Result.Failure)?.error
