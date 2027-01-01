package com.smartearedfox.data

import android.content.Context
import androidx.core.content.edit
import com.smartearedfox.domain.repository.TERMS_VERSION
import com.smartearedfox.domain.repository.TermsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY_ACCEPTED = "accepted"

/** Read at once: the first frame needs it. */
@Singleton
class TermsStore @Inject constructor(@ApplicationContext context: Context) : TermsRepository {
    private val preferences = context.getSharedPreferences("terms", Context.MODE_PRIVATE)
    private val mutableIsAccepted = MutableStateFlow(preferences.getInt(KEY_ACCEPTED, 0) >= TERMS_VERSION)
    override val isAccepted: StateFlow<Boolean> = mutableIsAccepted.asStateFlow()

    override fun accept() {
        preferences.edit { putInt(KEY_ACCEPTED, TERMS_VERSION) }
        mutableIsAccepted.value = true
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface TermsModule {
    @Binds
    fun terms(store: TermsStore): TermsRepository
}
