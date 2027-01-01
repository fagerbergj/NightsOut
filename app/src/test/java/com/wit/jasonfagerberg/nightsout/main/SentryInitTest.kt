package com.wit.jasonfagerberg.nightsout.main

import android.content.ContextWrapper
import io.sentry.android.core.SentryAndroidOptions
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class SentryInitTest {
    private val context = ContextWrapper(null)

    @Test
    fun `init is a no-op when dsn is empty`() {
        var initialized = false

        val result = SentryInit.init(
            context = context,
            dsn = "",
            environment = "debug",
            release = "com.example@1.0+1",
        ) { _, _ ->
            initialized = true
        }

        assertThat(result).isFalse()
        assertThat(initialized).isFalse()
    }

    @Test
    fun `init is a no-op when dsn is whitespace`() {
        var initialized = false

        val result = SentryInit.init(
            context = context,
            dsn = "   \t\n ",
            environment = "release",
            release = "com.example@1.0+1",
        ) { _, _ ->
            initialized = true
        }

        assertThat(result).isFalse()
        assertThat(initialized).isFalse()
    }

    @Test
    fun `init configures options with privacy-safe defaults when dsn is provided`() {
        val capturedOptions = SentryAndroidOptions()
        var initialized = false

        val result = SentryInit.init(
            context = context,
            dsn = "  https://public@example.invalid/1  ",
            environment = " release ",
            release = " com.wit.jasonfagerberg.nightsout@Rattata+1904 ",
        ) { _, configure ->
            initialized = true
            configure(capturedOptions)
        }

        assertThat(result).isTrue()
        assertThat(initialized).isTrue()
        assertThat(capturedOptions.dsn).isEqualTo("https://public@example.invalid/1")
        assertThat(capturedOptions.environment).isEqualTo("release")
        assertThat(capturedOptions.release).isEqualTo("com.wit.jasonfagerberg.nightsout@Rattata+1904")
        assertThat(capturedOptions.isSendDefaultPii).isFalse()
        assertThat(capturedOptions.tracesSampleRate).isEqualTo(0.0)
    }

    @Test
    fun `init keeps default environment and leaves release unset when blank`() {
        val defaultEnvironment = SentryAndroidOptions().environment
        val capturedOptions = SentryAndroidOptions()

        val result = SentryInit.init(
            context = context,
            dsn = "https://public@example.invalid/1",
            environment = "  ",
            release = "",
        ) { _, configure ->
            configure(capturedOptions)
        }

        assertThat(result).isTrue()
        assertThat(capturedOptions.environment).isEqualTo(defaultEnvironment)
        assertThat(capturedOptions.release).isNull()
    }

    @Test
    fun `formatRelease combines applicationId, versionName, and versionCode`() {
        val release = SentryInit.formatRelease(
            applicationId = "com.wit.jasonfagerberg.nightsout",
            versionName = "Rattata",
            versionCode = 1904,
        )

        assertThat(release).isEqualTo("com.wit.jasonfagerberg.nightsout@Rattata+1904")
    }
}
