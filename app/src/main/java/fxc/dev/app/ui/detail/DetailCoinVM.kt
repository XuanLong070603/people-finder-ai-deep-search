package fxc.dev.app.ui.detail

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.LanguageUtils.getCurrentAppLanguage
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.core.domain.model.coin.CoinDetail
import fxc.dev.core.domain.model.coin.CollectionCoin
import fxc.dev.core.domain.model.coin.ScanCoin
import fxc.dev.core.domain.model.request.ScanCoinRequest
import fxc.dev.core.domain.model.response.DetailCoinResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.repository.LocalRepository
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailCoinVM @Inject constructor(
    private val remoteRepository: RemoteRepository,
    private val localRepository: LocalRepository
) : BaseViewModel(){

    private val _detailState =
        MutableStateFlow<FetchApiState<ResultResponse<DetailCoinResponse>>>(FetchApiState.Init)
    val detailState = _detailState.asStateFlow()

    fun getDetailCoin(id: String) {
        viewModelScope.launch {
            remoteRepository.scanCoinDetail(ScanCoinRequest(id, getCurrentAppLanguage()))
                .map { FetchApiState.Success(it) }
                .onStart { _detailState.emit(FetchApiState.Start) }
                .catch { _detailState.emit(FetchApiState.Failure(it)) }
                .collect { _detailState.value = it }
        }
    }

    fun getCollectionCoinByScanCoinDetail(coinDetail: CoinDetail, scanCoin: ScanCoin): CollectionCoin {
        return CollectionCoin(
            title = scanCoin.subtitle,
            year = coinDetail.year.toString(),
            gradingLevel = coinDetail.gradingLevel.toString(),
            pricingReference = coinDetail.pricingReference.toString(),
            description = coinDetail.pricingExplanation.toString(),
            createdAt = System.currentTimeMillis(),
            coin = scanCoin,
            detail = coinDetail
        )
    }

    fun addCoinToHistory(collectionCoin: CollectionCoin) {
        viewModelScope.launch {
            localRepository.insertCoin(collectionCoin.copy(
                title = collectionCoin.coin.subtitle,
                pricingReference = collectionCoin.coin.pricingReference,
                createdAt = System.currentTimeMillis()))
                .collect()
        }
    }

    fun updateCoinInCollection(
        collectionId: Long,
        updatedCoin: CollectionCoin,
        callback: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val collection = localRepository.getCollectionById(collectionId).first()
                    ?: throw NullPointerException("Collection not found")

                val newCoins = collection.coins.map { coin ->
                    if (coin.id == updatedCoin.id) updatedCoin else coin
                }

                val updatedCollection = collection.copy(coins = newCoins)

                localRepository.updateCollection(updatedCollection).collect {
                    callback()
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getTotalCollectionValues(list: List<String>): String {
        var totalMin = 0.0
        var totalMax = 0.0

        list.forEach { price ->
            if (price.lowercase() == "n/a") return@forEach

            val parts = price.replace("$", "").split("-")
            if (parts.size != 2) return@forEach

            val min = parts[0].toDoubleOrNull() ?: 0.0
            val max = parts[1].toDoubleOrNull() ?: 0.0

            totalMin += min
            totalMax += max
        }

        return "$${"%.2f".format(totalMin)}-$${"%.2f".format(totalMax)}"
    }
}
