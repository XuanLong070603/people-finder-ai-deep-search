package fxc.dev.app.ui.main.home

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.article.Article
import fxc.dev.core.domain.model.coin.Collection
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.repository.LocalRepository
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class HomeVM @Inject constructor(
    private val repository: RemoteRepository,
    private val localRepository: LocalRepository
) : BaseViewModel() {

    private val _articles = MutableStateFlow<List<Article>>(emptyList())
    val articles: StateFlow<List<Article>> = _articles.asStateFlow()

    private val _coinCollectionState =
        MutableStateFlow<LocalState<List<Collection>>>(LocalState.Init())

    val coinCollectionState = _coinCollectionState.asStateFlow()

    private var currentLanguage = LanguageUtils.getCurrentAppLanguage()

    init {
        getCoinCollections()
    }

    fun getCoinCollections() {
        viewModelScope.launch {
            localRepository.getCollections().map {
                LocalState.Success(it) as LocalState<List<Collection>>
            }.onStart {
                emit(LocalState.Start())
            }.catch { e ->
                emit(LocalState.Failure(e))
            }.collect {
                _coinCollectionState.value = it
            }
        }
    }

    fun getTotalCollectionValues(list: List<CollectionCoin>): String {
        var totalMin = 0.0
        var totalMax = 0.0

        list.forEach { coin ->
            val priceRange = coin.coin.pricingReference
            if (priceRange.lowercase() == "n/a") return@forEach

            val parts = priceRange.replace("$", "").split("-")
            if (parts.size != 2) return@forEach

            val min = parts[0].toDoubleOrNull() ?: 0.0
            val max = parts[1].toDoubleOrNull() ?: 0.0

            totalMin += min
            totalMax += max
        }

        return "$${"%.2f".format(totalMin)}-$${"%.2f".format(totalMax)}"
    }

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

    fun reloadIfLanguageChanged() {
        val newLang = LanguageUtils.getCurrentAppLanguage()
        if (newLang != currentLanguage) {
            currentLanguage = newLang

            // reset paging
            currentPage = 1
            hasNextPage = true
            isLoading = false

            // clear data
            _articles.value = emptyList()

            // call lại API
            getArticles()
        }
    }
}
