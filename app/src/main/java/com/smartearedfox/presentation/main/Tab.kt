package com.smartearedfox.presentation.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.smartearedfox.R

enum class Tab(@param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    PAGES(R.string.tab_pages, R.drawable.ic_pages),
    SETTINGS(R.string.tab_settings, R.drawable.ic_settings),
}
