package com.wit.jasonfagerberg.nightsout.main

import android.app.Activity
import android.app.Application
import com.jakewharton.threetenabp.AndroidThreeTen
import com.wit.jasonfagerberg.nightsout.BuildConfig
import com.wit.jasonfagerberg.nightsout.di.appModule
import com.wit.jasonfagerberg.nightsout.di.settingsModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class NightsOutApplication : Application() {
    var mCurrentActivity: Activity? = null

    override fun onCreate() {
        super.onCreate()
        SentryInit.init(
            context = this,
            dsn = BuildConfig.SENTRY_DSN,
            environment = BuildConfig.SENTRY_ENVIRONMENT,
            release = SentryInit.formatRelease(
                applicationId = BuildConfig.APPLICATION_ID,
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
            ),
        )
        startKoin {
            androidContext(this@NightsOutApplication)
            modules(appModule, settingsModule)
        }
        // required by material-calendarview 2.x
        AndroidThreeTen.init(this)
    }
}
