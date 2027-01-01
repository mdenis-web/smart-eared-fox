package com.smartearedfox

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.data.appearance.withAppLanguage
import com.smartearedfox.domain.model.AppTheme
import com.smartearedfox.domain.repository.AppearanceRepository
import com.smartearedfox.domain.repository.TermsRepository
import com.smartearedfox.presentation.components.isLargeScreen
import com.smartearedfox.presentation.main.MainScreen
import com.smartearedfox.presentation.report.CrashOffer
import com.smartearedfox.presentation.start.StartScreen
import com.smartearedfox.presentation.theme.FoxTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var appearance: AppearanceRepository

    @Inject
    lateinit var terms: TermsRepository

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withAppLanguage())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val theme by appearance.theme.collectAsStateWithLifecycle()
            val isDark = when (theme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }
            LaunchedEffect(isDark) { showSystemBars(isDark) }
            val isUpright by appearance.isUpright.collectAsStateWithLifecycle()
            LaunchedEffect(isUpright) { setRotation(isUpright) }
            val isAccepted by terms.isAccepted.collectAsStateWithLifecycle()
            FoxTheme(isDark) {
                if (isAccepted) {
                    MainScreen()
                    CrashOffer()
                } else {
                    StartScreen(terms::accept)
                }
            }
        }
    }

    /** The icons of the system bars follow the theme of the app, which may differ from the system one. */
    private fun showSystemBars(isDark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    @SuppressLint("SourceLockedOrientationActivity")
    private fun setRotation(isUpright: Boolean) {
        requestedOrientation = if (isUpright && !resources.configuration.isLargeScreen()) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}
