package fxc.dev.app.ui.main.collection.stamp_collection

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.state.LocalState
import fxc.dev.core.domain.model.stamp.Stamp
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
class StampCollectionVM @Inject constructor(
    private val localRepository: LocalRepository
) : BaseViewModel(){
    private val _stampCollectionState =
        MutableStateFlow<LocalState<List<Stamp>>>(LocalState.Init())
    val stampCollectionState = _stampCollectionState.asStateFlow()

    init {
        getStampCollection()
    }

    fun getStampCollection() {
        viewModelScope.launch {
            localRepository.getAllStamps().map {
                LocalState.Success(it) as LocalState<List<Stamp>>
            }.onStart {
                emit(LocalState.Start())
            }.catch {
                emit(LocalState.Failure(it))
            }.collect {
                _stampCollectionState.value = it
            }
        }
    }

    fun deleteStamp(stamp: Stamp) {
        viewModelScope.launch {
            localRepository.deleteStamp(stamp).collect()
        }
    }
}
