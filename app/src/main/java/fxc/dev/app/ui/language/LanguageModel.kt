package fxc.dev.app.ui.language

import androidx.annotation.DrawableRes

data class LanguageModel(
    val title: String,
    val languageCode: String?,
    @param:DrawableRes val image: Int,
    val country: String = "",
    var checked: Boolean = false,
    val isRtl: Boolean = false
){
    fun getLocaleCountry(): String = "${languageCode}-$country"
}
