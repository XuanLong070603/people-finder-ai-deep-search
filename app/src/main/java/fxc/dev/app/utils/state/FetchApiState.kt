package fxc.dev.app.utils.state

sealed class FetchApiState<out T> {
    data object Init : FetchApiState<Nothing>()
    data object Start : FetchApiState<Nothing>()
    data class Failure(val throwable: Throwable?) : FetchApiState<Nothing>()
    data class Success<T>(val data: T) : FetchApiState<T>()
}
