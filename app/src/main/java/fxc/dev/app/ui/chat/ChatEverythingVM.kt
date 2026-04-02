package fxc.dev.app.ui.chat

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.BuildConfig
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.DeviceUtils
import fxc.dev.app.utils.LanguageUtils
import fxc.dev.app.utils.state.FetchApiState
import fxc.dev.core.domain.model.request.ChatEverythingRequest
import fxc.dev.core.domain.model.response.ChatEverythingResponse
import fxc.dev.core.domain.model.response.ResultResponse
import fxc.dev.core.domain.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatEverythingVM @Inject constructor(
    private val remoteRepository: RemoteRepository
) : BaseViewModel() {
    private val _messagesState = MutableStateFlow<List<ChatItem>>(emptyList())
    val messagesState = _messagesState.asStateFlow()

    private val _chatState =
        MutableStateFlow<FetchApiState<ResultResponse<ChatEverythingResponse>>>(FetchApiState.Init)
    val chatState = _chatState.asStateFlow()

    fun askAI(context: Context, message: String, imageUrl: String) {
        viewModelScope.launch {
            _messagesState.getAndUpdate {
                it + ChatItem(message = message, isSentByUser = true)
            }
            remoteRepository.chatEverything(
                ChatEverythingRequest(
                    text = message,
                    imageUrl = imageUrl,
                    languageCode = LanguageUtils.getCurrentAppLanguageCountry(),
                    deviceID = DeviceUtils.getDeviceId(context),
                    appID = BuildConfig.APPLICATION_ID,
                    controllerKey = "/chat-gpt/image-assistant"
                )
            ).map { FetchApiState.Success(it) }
                .onStart { _chatState.value = FetchApiState.Start }
                .catch { _chatState.value = FetchApiState.Failure(it) }
                .collect { _chatState.value = it }
        }
    }

    fun answerAI(message: String) {
        viewModelScope.launch {
            _messagesState.getAndUpdate { list ->
                list.mapIndexed { i, item ->
                    if (item.isLoading) return@getAndUpdate list.toMutableList().apply {
                        this[i] = item.copy(isLoading = false, message = message)
                    }
                    null
                }
                list + ChatItem(message = message)
            }
            _chatState.value = FetchApiState.Init
        }
    }

    fun loadingAI() {
        viewModelScope.launch {
            _messagesState.getAndUpdate {
                it + ChatItem(isLoading = true)
            }
        }
    }

}
