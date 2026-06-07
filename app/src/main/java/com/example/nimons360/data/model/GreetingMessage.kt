package com.example.nimons360.data.model

import java.time.LocalTime

fun greetingLabel(time: LocalTime = LocalTime.now()): String {
    return when {
        !time.isBefore(LocalTime.of(5, 0)) && time.isBefore(LocalTime.of(12, 0)) -> "Good Morning"
        !time.isBefore(LocalTime.of(12, 0)) && time.isBefore(LocalTime.of(18, 0)) -> "Good Afternoon"
        else -> "Good Night"
    }
}

fun greetingMessage(targetName: String, time: LocalTime = LocalTime.now()): String {
    val firstName = targetName.trim().substringBefore(' ').ifBlank { targetName.trim() }
    return "${greetingLabel(time)}, $firstName!"
}
