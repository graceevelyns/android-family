package com.example.nimons360.data.repository

import com.google.gson.JsonParser

sealed interface AppError {
    data object Offline : AppError
    data object EmptyResponse : AppError
    data class Http(val code: Int, val reason: String?) : AppError
    data class Unknown(val reason: String?) : AppError
}

internal fun retrofit2.Response<*>.toHttpError(): AppError.Http {
    val errorDetail = errorBody()
        ?.string()
        ?.extractErrorMessage()
        ?.takeIf { it.isNotBlank() }

    return AppError.Http(
        code = code(),
        reason = errorDetail ?: message().takeIf { it.isNotBlank() }
    )
}

private fun String.extractErrorMessage(): String {
    return runCatching {
        val json = JsonParser.parseString(this).asJsonObject
        when {
            json.has("message") -> json.get("message").asString
            json.has("error") -> {
                val error = json.get("error")
                if (error.isJsonObject && error.asJsonObject.has("message")) {
                    error.asJsonObject.get("message").asString
                } else {
                    error.asString
                }
            }
            else -> this
        }
    }.getOrDefault(this)
}
