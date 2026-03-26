package fxc.dev.app.ui.main.collection.my_collection

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.Collection
import fxc.dev.core.domain.model.CollectionCoin
import fxc.dev.core.domain.repository.LocalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.collections.filter
import kotlin.collections.forEach
import kotlin.let
import kotlin.text.format
import kotlin.text.lowercase
import kotlin.text.replace
import kotlin.text.split
import kotlin.text.toDoubleOrNull

@HiltViewModel
class MySingleCollectionVM @Inject constructor(
    private val localRepository: LocalRepository
) : BaseViewModel() {

    private val _collectionState = MutableStateFlow<LocalState<Collection>>(LocalState.Init())
    val collectionState = _collectionState.asStateFlow()

    fun getCollectionById(id: Long) {
        viewModelScope.launch {
            localRepository.getCollectionById(id)
                .map { collection ->
                    collection?.let { LocalState.Success(it) }
                        ?: LocalState.Failure(kotlin.NullPointerException("Collection null"))
                }
                .onStart { emit(LocalState.Start()) }
                .catch { e -> emit(LocalState.Failure(e)) }
                .collect { state ->
                    _collectionState.value = state
                }
        }
    }

    fun getTotalCollectionValues(list: List<CollectionCoin>): String {
        var totalMin = 0.0
        var totalMax = 0.0

        list.forEach { coin ->
            val priceRange = coin.pricingReference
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

    fun deleteCoinInCollection(coinId: String) {
        viewModelScope.launch {
            val currentState = _collectionState.value

            if (currentState !is LocalState.Success) {
                _collectionState.value = LocalState.Failure(
                    kotlin.IllegalStateException("Collection not loaded yet")
                )
                return@launch
            }

            val collection = currentState.data

            val newCoins = collection.coins.filter { it.id.toString() != coinId }

            val updated = collection.copy(coins = newCoins)

            localRepository.updateCollection(updated)
                .catch { e ->
                    _collectionState.value = LocalState.Failure(e)
                }
                .collect {
                    _collectionState.value = LocalState.Success(updated)
                }
        }
    }


}
