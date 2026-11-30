package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AuthState
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.KalarFlixAdminTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name and sql migration resource are bundled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Kalar Flix Admin", context.getString(R.string.app_name))
        val sql = context.resources.openRawResource(R.raw.kalar_flix_migration)
            .bufferedReader().use { it.readText() }
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS public.ads"))
        assertTrue(sql.contains("register_device_session"))
    }

    @Test
    fun `login screen renders Kurdish RTL controls and submit button`() {
        composeRule.setContent {
            KalarFlixAdminTheme(language = AppLanguage.KURDISH_SORANI) {
                LoginScreen(
                    authState = AuthState.Unauthenticated,
                    onSignIn = { _, _ -> },
                    onClearError = {},
                    onToggleLanguage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_email_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().assertIsDisplayed()
    }
}
