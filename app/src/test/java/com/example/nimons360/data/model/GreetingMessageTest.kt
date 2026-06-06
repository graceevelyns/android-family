package com.example.nimons360.data.model

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingMessageTest {
    @Test
    fun `greeting label follows local time boundaries`() {
        assertEquals("Good Night", greetingLabel(LocalTime.of(4, 59)))
        assertEquals("Good Morning", greetingLabel(LocalTime.of(5, 0)))
        assertEquals("Good Morning", greetingLabel(LocalTime.of(11, 59)))
        assertEquals("Good Afternoon", greetingLabel(LocalTime.of(12, 0)))
        assertEquals("Good Afternoon", greetingLabel(LocalTime.of(17, 59)))
        assertEquals("Good Night", greetingLabel(LocalTime.of(18, 0)))
    }

    @Test
    fun `greeting message uses first name`() {
        assertEquals(
            "Good Morning, Rafi!",
            greetingMessage("Rafi Naufal", LocalTime.of(9, 41))
        )
    }
}
