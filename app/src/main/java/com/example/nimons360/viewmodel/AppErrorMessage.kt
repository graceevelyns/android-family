package com.example.nimons360.viewmodel

import android.content.Context
import androidx.annotation.StringRes
import com.example.nimons360.R
import com.example.nimons360.data.repository.AppError

internal fun AppError.toUserMessage(
    context: Context,
    @StringRes fallbackFormatResId: Int
): String {
    return when (this) {
        AppError.Offline -> context.getString(R.string.disconnected_message)
        AppError.EmptyResponse -> context.getString(
            fallbackFormatResId,
            context.getString(R.string.error_empty_response)
        )
        is AppError.Http -> {
            val detail = reason ?: context.getString(R.string.error_http_code, code)
            context.getString(fallbackFormatResId, detail)
        }
        is AppError.Unknown -> {
            val detail = reason ?: context.getString(R.string.error_unknown)
            context.getString(fallbackFormatResId, detail)
        }
    }
}
