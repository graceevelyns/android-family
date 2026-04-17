package com.example.nimons360.data.repository

sealed interface AppError {
    data object Offline : AppError
    data object EmptyResponse : AppError
    data class Http(val code: Int, val reason: String?) : AppError
    data class Unknown(val reason: String?) : AppError
}

internal fun retrofit2.Response<*>.toHttpError(): AppError.Http {
    return AppError.Http(
        code = code(),
        reason = message().takeIf { it.isNotBlank() }
    )
}
