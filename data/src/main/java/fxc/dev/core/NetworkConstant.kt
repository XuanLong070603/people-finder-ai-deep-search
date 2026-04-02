package fxc.dev.core

object NetworkConstant {
    const val COIN_API_SERVER = "https://coins-banknotes.fuentechsoft.com/coin/api/v1/"
    const val STAMP_API_SERVER = "https://stamp-api.fuentechsoft.com/api/v1/"
    const val SCAN_API_SERVER = "https://scanner-services.fuentechsoft.com/"
    const val DEVICE_API_SERVER = "https://appletracking.mobiletoolpro.org/api/"
    const val TIME_OUT = 30_000L
    const val CACHE_SIZE = (5 * 1024 * 1024).toLong()
    const val IS_DEBUG = true
}
