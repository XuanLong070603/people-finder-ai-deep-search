package fxc.dev.app.ui.article

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.core.domain.model.article.Article
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class ArticleVM @Inject constructor(
    private val repository: RemoteRepository
) : BaseViewModel() {
    private val _articles = MutableStateFlow<List<Article>>(emptyList())
    val articles: StateFlow<List<Article>> = _articles.asStateFlow()

    private var currentPage = 1
    private var hasNextPage = true
    private var isLoading = false

    init {
        getArticles()
    }

    fun getArticles() {
        if (isLoading || !hasNextPage) return

        isLoading = true

        viewModelScope.launch {
            try {
                Timber.d("HomeVM: Fetching articles page $currentPage")

                val response = repository.getArticles(currentPage, LanguageUtils.getCurrentAppLanguage()).first()

                val currentList = _articles.value.toMutableList()
                currentList.addAll(response.data)
                _articles.value = currentList

                hasNextPage = response.hasNextPage
                if (hasNextPage) currentPage++

            } catch (e: Exception) {
                Timber.e(e, "HomeVM: Failed to fetch articles")
            } finally {
                isLoading = false
            }
        }
    }
}
