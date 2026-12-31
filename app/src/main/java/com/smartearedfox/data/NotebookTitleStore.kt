package com.smartearedfox.data

import android.content.Context
import androidx.core.content.edit
import com.smartearedfox.domain.repository.NotebookTitleRepository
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

private const val KEY_TITLE = "title"

@Singleton
class NotebookTitleStore @Inject constructor(@ApplicationContext context: Context) : NotebookTitleRepository {
    private val preferences = context.getSharedPreferences("notebook", Context.MODE_PRIVATE)
    private val mutableTitle = MutableStateFlow(preferences.getString(KEY_TITLE, null))
    override val title: StateFlow<String?> = mutableTitle.asStateFlow()

    override fun setTitle(title: String?) {
        preferences.edit { putString(KEY_TITLE, title) }
        mutableTitle.value = title
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface NotebookTitleModule {
    @Binds
    fun title(store: NotebookTitleStore): NotebookTitleRepository
}
