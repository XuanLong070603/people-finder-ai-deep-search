package fxc.dev.app.ui.main.collection.my_collection

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.coin.Collection
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.repository.LocalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class MyCollectionVM @Inject constructor(
    private val localRepository: LocalRepository
) : BaseViewModel() {
    private val _coinCollectionState =
        MutableStateFlow<LocalState<List<CollectionWithSelector>>>(LocalState.Init())

    val coinCollectionState = _coinCollectionState.asStateFlow()

    private val _insertState = MutableStateFlow<Boolean?>(null)
    val insertResult = _insertState.asStateFlow()

    init {
        getCoinCollections()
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

    fun getCoinCollections() {
        viewModelScope.launch {
            localRepository.getCollections().map {
                LocalState.Success(it.map { coinCollection ->
                    CollectionWithSelector(coinCollection, false)
                }) as LocalState<List<CollectionWithSelector>>
            }.onStart {
                emit(LocalState.Start())
            }.catch { e ->
                emit(LocalState.Failure(e))
            }.collect {
                _coinCollectionState.value = it
            }
        }
    }

    fun addCoinCollection(name: String, coins: List<CollectionCoin>) {
        viewModelScope.launch {
            _insertState.value = null

            try {
                val newCollection = Collection(
                    name = name,
                    coins = emptyList(),
                    createdAt = System.currentTimeMillis()
                )

                val insertedId = localRepository
                    .insertCollection(newCollection)
                    .first()

                val updatedCoins = coins.map {
                    it.copy(collectionId = insertedId)
                }

                val updatedCollection = newCollection.copy(
                    id = insertedId,
                    coins = updatedCoins
                )

                localRepository.updateCollection(updatedCollection).first()

                _insertState.value = true

            } catch (_: Exception) {
                _insertState.value = false
            }
        }
    }

    fun addCoinToSelectedCollections(coin: CollectionCoin, onEmpty: () -> Unit = {}) {
        viewModelScope.launch {

            _insertState.value = null

            val currentList =
                (_coinCollectionState.value as? LocalState.Success)?.data ?: return@launch

            val selectedCollections = currentList.filter { it.second }
            if (selectedCollections.isEmpty()) {
                _insertState.value = false
                withContext(Dispatchers.Main) {
                    onEmpty.invoke()
                }
                return@launch
            }

            var success = true

            selectedCollections.forEach { selectedCollection ->
                try {
                    val collection =
                        localRepository.getCollectionById(selectedCollection.first.id).first()
                            ?: run {
                                success = false
                                return@forEach
                            }

                    val coins = collection.coins.toMutableList()
                    val index = coins.indexOfFirst { it.coin.id == coin.coin.id }
                    val newCoin = CollectionCoin(
                        collectionId = collection.id,
                        coin = coin.coin,
                        detail = coin.detail,
                        title = coin.title,
                        year = coin.year,
                        pricingReference = coin.pricingReference,
                        gradingLevel = coin.gradingLevel,
                        description = coin.description,
                        createdAt = coin.createdAt
                    )
                    if (index >= 0) {
                        // coin đã tồn tại → cập nhật dữ liệu
                        coins[index] = newCoin
                    } else {
                        // coin chưa có → thêm mới
                        coins.add(newCoin)
                    }

                    val updatedCollection = collection.copy(coins = coins)
                    localRepository.updateCollection(updatedCollection).first()

                } catch (_: Exception) {
                    success = false
                }
            }

            _insertState.value = success
        }
    }

    fun toggleSelectedCollection(collectionId: Long) {
        (_coinCollectionState.value as? LocalState.Success)?.data
            ?.map {
                if (it.first.id == collectionId) it.copy(second = !it.second)
                else it
            }
            ?.let { _coinCollectionState.value = LocalState.Success(it) }
    }

    fun updateCollection(collection: Collection) {
        viewModelScope.launch {
            localRepository.updateCollection(collection).collect()
        }
    }

    fun deleteCollection(collection: Collection) {
        viewModelScope.launch {
            localRepository.deleteCollection(collection).collect()
        }
    }

    fun isDuplicateCollectionName(name: String): Boolean {
        val state = _coinCollectionState.value

        if (state !is LocalState.Success) return false

        return state.data.any { (collection, _) ->
            collection.name.equals(name, ignoreCase = false)
        }
    }
}
