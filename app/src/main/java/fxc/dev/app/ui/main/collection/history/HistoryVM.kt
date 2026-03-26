package fxc.dev.app.ui.main.collection.history

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.CollectionCoin
import fxc.dev.core.domain.repository.LocalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryVM @Inject constructor(
    private val localRepository: LocalRepository
) : BaseViewModel(){
    private val _historyState = MutableStateFlow<LocalState<List<CollectionCoin>>>(LocalState.Init())
    val historyState = _historyState.asStateFlow()

    init {
        getHistory()
    }

    fun getHistory() {
        viewModelScope.launch {
            localRepository.getAllCoins().map {
                LocalState.Success(it)
            }.onStart {
                _historyState.emit(LocalState.Start())
            }.catch {
                _historyState.emit(LocalState.Failure(it))
            }.collect {
                _historyState.value = it
            }
        }
    }

    fun deleteHistory(coin: CollectionCoin) {
        viewModelScope.launch {
            localRepository.deleteCoin(coin).collect()
        }
    }
}