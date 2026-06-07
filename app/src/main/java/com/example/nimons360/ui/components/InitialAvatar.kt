package com.example.nimons360.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun InitialAvatar(
    name: String,
    index: Int,
    modifier: Modifier = Modifier,
    sizeDp: Int = 40,
    textSize: TextUnit = 20.sp,
    contentDescription: String? = name
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(avatarColor(index))
            .then(
                if (contentDescription != null) {
                    Modifier.semantics {
                        this.contentDescription = contentDescription
                    }
                } else {
                    Modifier.clearAndSetSemantics { }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.firstOrNull()?.uppercase() ?: "",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = textSize
            )
        )
    }
}

@Composable
fun ProfileAvatar(
    name: String,
    index: Int,
    profileImageUrl: String?,
    profileImageCacheKey: String? = null,
    modifier: Modifier = Modifier,
    sizeDp: Int = 40,
    textSize: TextUnit = 20.sp,
    contentDescription: String? = name
) {
    val normalizedUrl = normalizeProfileImageUrl(profileImageUrl, profileImageCacheKey)
    val failedUrl = remember { mutableStateOf<String?>(null) }

    if (normalizedUrl == null || failedUrl.value == normalizedUrl) {
        InitialAvatar(
            name = name,
            index = index,
            modifier = modifier,
            sizeDp = sizeDp,
            textSize = textSize,
            contentDescription = contentDescription
        )
        return
    }

    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(normalizedUrl)
            .crossfade(true)
            .listener(
                onError = { _, _ ->
                    failedUrl.value = normalizedUrl
                }
            )
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics {
                        this.contentDescription = contentDescription
                    }
                } else {
                    Modifier.clearAndSetSemantics { }
                }
            )
    )
}

fun avatarColor(index: Int): Color {
    val colors = listOf(
        Color(0xFF1967D2),
        Color(0xFFD93025),
        Color(0xFF137333),
        Color(0xFFE8710A),
        Color(0xFF9334E6)
    )
    return colors[index % colors.size]
}

private fun normalizeProfileImageUrl(profileImageUrl: String?, cacheKey: String?): String? {
    val trimmedUrl = profileImageUrl?.trim().orEmpty()
    if (trimmedUrl.isBlank()) return null

    val normalizedUrl = when {
        trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true) -> trimmedUrl
        trimmedUrl.startsWith("/") -> "$API_BASE_URL$trimmedUrl"
        else -> "$API_BASE_URL/$trimmedUrl"
    }

    return normalizedUrl.withCacheKey(cacheKey)
}

private fun String.withCacheKey(cacheKey: String?): String {
    val safeCacheKey = cacheKey?.trim().orEmpty()
    if (safeCacheKey.isBlank()) return this

    val separator = if (contains("?")) "&" else "?"
    return "$this${separator}v=$safeCacheKey"
}

private const val API_BASE_URL = "https://mad.labpro.hmif.dev"
