package com.smartearedfox

import android.app.Application
import com.smartearedfox.data.appearance.AppearanceStore
import com.smartearedfox.data.crashlog.saveCrashes
import com.smartearedfox.domain.usecase.EraseOldTrash
import com.smartearedfox.speech.SpeechRecognizer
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

    @Inject
    lateinit var recognizer: SpeechRecognizer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        saveCrashes(this)
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        appearance.applyThemeToLaunchWindow()
        scope.launch { eraseOldTrash() }
    }

    /** A hidden app with less memory lives longer. The model loads again in a moment, and the sound waits for it. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) recognizer.release()
    }
}
