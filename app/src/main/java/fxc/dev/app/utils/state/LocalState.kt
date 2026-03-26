package fxc.dev.app.utils.state

sealed class LocalState<out T> {
    data class Init<T>(val nothing: Nothing? = null) : LocalState<T>()
    data class Start<T>(val nothing: Nothing? = null) : LocalState<T>()
    data class Success<T>(val data: T) : LocalState<T>()
    data class Failure<T>(val throwable: Throwable?) : LocalState<T>()
}




