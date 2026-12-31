package com.smartearedfox.presentation.settings

import androidx.lifecycle.ViewModel
import com.smartearedfox.domain.model.AppLanguage
import com.smartearedfox.domain.model.AppTheme
import com.smartearedfox.domain.repository.AppearanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class SettingsViewModel @Inject constructor(private val appearance: AppearanceRepository) : ViewModel() {
    val theme: StateFlow<AppTheme> = appearance.theme
    val isUpright: StateFlow<Boolean> = appearance.isUpright

    fun language(): AppLanguage = appearance.language()

    fun onThemeChange(theme: AppTheme) = appearance.setTheme(theme)

    fun onLanguageChange(language: AppLanguage) = appearance.setLanguage(language)

    fun onUprightChange(isUpright: Boolean) = appearance.setUpright(isUpright)
}
