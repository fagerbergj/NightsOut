package com.wit.jasonfagerberg.nightsout.main

import android.content.Context
import io.sentry.android.core.SentryAndroid
import io.sentry.android.core.SentryAndroidOptions

internal object SentryInit {
    fun formatRelease(
        applicationId: String,
        versionName: String,
        versionCode: Int,
    ): String = "$applicationId@$versionName+$versionCode"

    fun configureOptions(
        options: SentryAndroidOptions,
        dsn: String,
        environment: String,
        release: String,
    ) {
        options.dsn = dsn
        if (environment.isNotEmpty()) {
            options.environment = environment
        }
        if (release.isNotEmpty()) {
            options.release = release
        }
        options.isSendDefaultPii = false
        options.tracesSampleRate = 0.0
    }

    fun init(
        context: Context,
        dsn: String,
        environment: String,
        release: String,
        initializer: (Context, (SentryAndroidOptions) -> Unit) -> Unit = { ctx, configure ->
            SentryAndroid.init(ctx) { options -> configure(options) }
        },
    ): Boolean {
        val trimmedDsn = dsn.trim()
        if (trimmedDsn.isEmpty()) return false

        val trimmedEnvironment = environment.trim()
        val trimmedRelease = release.trim()
        initializer(context) { options ->
            configureOptions(options, trimmedDsn, trimmedEnvironment, trimmedRelease)
        }
        return true
    }
}
