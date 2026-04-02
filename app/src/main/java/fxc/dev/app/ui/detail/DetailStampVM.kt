package fxc.dev.app.ui.detail

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.core.domain.model.response.DetailStampResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.model.stamp.Stamp
import fxc.dev.core.domain.model.stamp.StampDetail
import fxc.dev.core.domain.repository.LocalRepository
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

@HiltViewModel
class DetailStampVM @Inject constructor(
    private val localRepository: LocalRepository,
    private val remoteRepository: RemoteRepository
) : BaseViewModel() {
    private val _detailsApiFlowS =
        MutableStateFlow<FetchApiState<ResultResponse<DetailStampResponse>>>(FetchApiState.Init)
    val detailsApiFlowS = _detailsApiFlowS.asStateFlow()

    private val _existItemFlowS = MutableStateFlow(false)
    val existItemFlowS = _existItemFlowS.asStateFlow()

    private val insertTriggerS =
        MutableSharedFlow<Stamp>(extraBufferCapacity = 64)

    private val deleteTriggerS =
        MutableSharedFlow<Stamp>(extraBufferCapacity = 64)

    init {
        insertTriggerS
            .flatMapLatest {
                if (it.createdAt == 0L) {
                    it.createdAt = System.currentTimeMillis()
                }
                localRepository.insertStamp(it)
            }
            .launchIn(viewModelScope)

        deleteTriggerS
            .flatMapLatest {
                localRepository.deleteStamp(it)
            }
            .launchIn(viewModelScope)
    }

    fun fetchApiDetails(id: String) {
        remoteRepository.scanStampDetail(id, LanguageUtils.getCurrentAppLanguageCountry())
            .map { FetchApiState.Success(it) }
            .onStart { _detailsApiFlowS.emit(FetchApiState.Start) }
            .catch { _detailsApiFlowS.emit(FetchApiState.Failure(it)) }
            .onEach { _detailsApiFlowS.tryEmit(it) }
            .launchIn(viewModelScope)
    }

    fun checkExist(itemId: String) {
        localRepository.checkStampExists(itemId)
            .onEach {
                _existItemFlowS.tryEmit(it)
            }
            .launchIn(viewModelScope)
    }

    fun insertStamp(stampObject: Stamp) = insertTriggerS.tryEmit(stampObject)

    fun deleteStamp(stampObject: Stamp) = deleteTriggerS.tryEmit(stampObject)

    fun stampDetailToObject(detail: StampDetail): Stamp {
        return Stamp(
            id = detail.id,
            title = detail.title,
            country = detail.country,
            image = detail.image,
            series = detail.series,
            themes = detail.themes,
            issuedOn = detail.issuedOn,
            colors = detail.colors,
            originUrl = detail.originUrl
        )
    }
}
