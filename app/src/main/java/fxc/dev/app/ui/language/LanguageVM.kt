package fxc.dev.app.ui.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fxc.dev.app.ui.base.BaseViewModel
import fxc.dev.app.utils.LanguageUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LanguageVM @Inject constructor() : BaseViewModel(){
    private val _selectionLanguage = MutableStateFlow<String?>(null)
    val selectionLanguage = _selectionLanguage.asStateFlow()

    val languagesState = MutableStateFlow(LanguageUtils.languages)

    var isConfirmSelectLanguage = false

    init {
        viewModelScope.launch {
            combine(
                flowOf(LanguageUtils.languages),
                _selectionLanguage
            ) { languages, selectionLanguage ->
                languages.map { it.copy(checked = it.languageCode == selectionLanguage) }
            }.collect(languagesState::emit)
        }
    }

    fun selectionLanguage(languageModel: LanguageModel) {
        viewModelScope.launch {
            _selectionLanguage.getAndUpdate { languageModel.languageCode }
        }
    }

    fun confirmSelectLanguage() : Boolean {
        val selectionLanguageCode = languagesState.value.firstOrNull { it.checked }?.languageCode
        if (!selectionLanguageCode.isNullOrEmpty()) {
            isConfirmSelectLanguage = true
            // Set selected language
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(
                    selectionLanguageCode
                )
            )
            return true
        } else {
            // Set to System language
            //AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            return false
        }
    }

    fun getCurrentAppLanguage(): String? {
        return if (!AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.getApplicationLocales()[0]!!.language
        } else {
            null
        }
    }
}
