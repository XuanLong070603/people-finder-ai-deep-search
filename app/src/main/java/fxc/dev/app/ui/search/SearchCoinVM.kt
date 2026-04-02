package fxc.dev.app.ui.search

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.core.domain.model.country.Countries
import fxc.dev.core.domain.model.coin.Coin
import fxc.dev.core.domain.model.coin.ScanCoin
import fxc.dev.core.domain.model.coin.ScanCoinImage
import fxc.dev.core.domain.repository.LocalRepository
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import javax.inject.Inject

@HiltViewModel
class SearchCoinVM @Inject constructor(
    private val remoteRepository: RemoteRepository,
    private val localRepository: LocalRepository
) : BaseViewModel(){
    val searchState: SharedFlow<FetchApiState<List<Coin>>>
    private val searchS = MutableSharedFlow<Triple<String, String, Int>>(extraBufferCapacity = 64)
    var hasNextPage: Boolean = false
    private val coins = mutableListOf<Coin>()

    init {
        searchState = searchS
            .flatMapLatest { input ->
                remoteRepository.searchCoins(input.first, input.second, input.third)
                    .map {
                        hasNextPage = it.hasNextPage
                        if (input.third == 0) {
                            coins.clear()
                        }
                        coins.addAll(it.data)
                        FetchApiState.Success(coins) as FetchApiState<List<Coin>>
                    }
                    .onStart { emit(FetchApiState.Start) }
                    .catch { err -> emit(FetchApiState.Failure(err)) }
            }.shareIn(
                viewModelScope,
                SharingStarted.Lazily,
            )
    }

    fun searchCoins(title: String, country: String, page: Int) =
        searchS.tryEmit(Triple(title, country, page))
    fun getCountries(context: Context): Flow<List<Countries>> =
        localRepository.getCountriesDataFromJson(context)

    fun getScanCoinFromCoin(coin: Coin) : ScanCoin {
        return ScanCoin(
            id = coin.id,
            title = coin.title.toString(),
            subtitle = coin.title.toString(),
            image = ScanCoinImage(flag = coin.flag.toString(), images = coin.images),
            flag = coin.flag.toString(),
            diameter = "",
            countryRegion = coin.countryRegion.toString(),
            pricingReference = coin.pricingReference.toString()
        )
    }
}
