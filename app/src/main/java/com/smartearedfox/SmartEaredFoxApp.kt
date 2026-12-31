package com.smartearedfox

import android.app.Application
import com.smartearedfox.data.appearance.AppearanceStore
import com.smartearedfox.domain.usecase.EraseOldTrash
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltAndroidApp
class SmartEaredFoxApp : Application() {
    @Inject
    lateinit var appearance: AppearanceStore

    @Inject
    lateinit var eraseOldTrash: EraseOldTrash
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        appearance.applyThemeToLaunchWindow()
        scope.launch { eraseOldTrash() }
    }
}
