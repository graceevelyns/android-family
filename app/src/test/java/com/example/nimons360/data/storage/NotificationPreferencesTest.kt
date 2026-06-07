package com.example.nimons360.data.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotificationPreferencesTest {
    private lateinit var context: Context
    private lateinit var preferences: NotificationPreferences

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        clearPreferences()
        preferences = NotificationPreferences(context)
    }

    @After
    fun tearDown() {
        clearPreferences()
    }

    @Test
    fun `notifications are disabled by default`() {
        assertFalse(preferences.isEnabled())
    }

    @Test
    fun `notification preference persists changes`() {
        preferences.setEnabled(true)
        assertTrue(preferences.isEnabled())

        preferences.setEnabled(false)
        assertFalse(preferences.isEnabled())
    }

    private fun clearPreferences() {
        context.getSharedPreferences("notification_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }
}
