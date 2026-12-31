package com.smartearedfox

import android.app.Application
import com.smartearedfox.data.appearance.AppearanceStore
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import timber.log.Timber

@HiltAndroidApp
class SmartEaredFoxApp : Application() {
    @Inject
    lateinit var appearance: AppearanceStore

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        appearance.applyThemeToLaunchWindow()
    }
}
