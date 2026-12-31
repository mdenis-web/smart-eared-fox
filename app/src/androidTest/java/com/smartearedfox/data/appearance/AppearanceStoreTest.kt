package com.smartearedfox.data.appearance

import android.content.Context
import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.domain.model.AppTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppearanceStoreTest {
    /** Keeps the settings of the app itself untouched. */
    private val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
        override fun getSharedPreferences(name: String, mode: Int) = super.getSharedPreferences("test_$name", mode)
    }

    @After
    fun clear() {
        AppearanceStore(context).setTheme(AppTheme.SYSTEM)
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun appTurnsAndFollowsTheSystemThemeAtFirst() {
        val store = AppearanceStore(context)
        assertEquals(false, store.isUpright.value)
        assertEquals(AppTheme.SYSTEM, store.theme.value)
    }

    @Test
    fun choiceIsKeptAfterRestart() {
        AppearanceStore(context).apply {
            setUpright(true)
            setTheme(AppTheme.DARK)
        }
        val reopened = AppearanceStore(context)
        assertEquals(true, reopened.isUpright.value)
        assertEquals(AppTheme.DARK, reopened.theme.value)
    }

    @Test
    fun unknownThemeBecomesTheSystemOne() {
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putString("theme", "SEPIA").commit()
        assertEquals(AppTheme.SYSTEM, AppearanceStore(context).theme.value)
    }
}
