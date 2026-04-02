package fxc.dev.app.utils

import androidx.appcompat.app.AppCompatDelegate
import fxc.dev.app.R
import fxc.dev.app.ui.language.LanguageModel

object LanguageUtils {
    val languages = listOf(
        LanguageModel(
            title = "中文",
            image = R.drawable.ic_chinese,
            languageCode = "zh",
            country = "CN"
        ),
        LanguageModel(
            title = "हिन्दी",
            image = R.drawable.ic_india,
            languageCode = "hi",
            country = "IN"
        ),
        LanguageModel(
            title = "Español",
            image = R.drawable.ic_spanish,
            languageCode = "es",
            country = "ES"
        ),
        LanguageModel(
            title = "العربية",
            image = R.drawable.ic_arabic,
            languageCode = "ar",
            country = "SA",
            isRtl = true
        ),
        LanguageModel(
            title = "Français",
            image = R.drawable.ic_french,
            languageCode = "fr",
            country = "FR"
        ),
        LanguageModel(
            title = "বাংলা",
            image = R.drawable.ic_bengali,
            languageCode = "bn",
            country = "BD"
        ),
        LanguageModel(
            title = "Português",
            image = R.drawable.ic_portuguese,
            languageCode = "pt",
            country = "PT"
        ),
        LanguageModel(
            title = "Kiswahili",
            image = R.drawable.ic_swahili,
            languageCode = "sw",
            country = "TZ"
        ),
        LanguageModel(
            title = "English",
            image = R.drawable.ic_english,
            languageCode = "en",
            country = "US"
        ),
        LanguageModel(
            title = "Bahasa Indonesia",
            image = R.drawable.ic_indonesian,
            languageCode = "id",
            country = "ID"
        ),
        LanguageModel(
            title = "日本語",
            image = R.drawable.ic_japan,
            languageCode = "ja",
            country = "JP"
        ),
        LanguageModel(
            title = "Deutsch",
            image = R.drawable.ic_german,
            languageCode = "de",
            country = "DE"
        ),
        LanguageModel(
            title = "ਪੰਜਾਬੀ",
            image = R.drawable.ic_punjabi,
            languageCode = "pa",
            country = "PK"
        ),
        LanguageModel(
            title = "فارسی",
            image = R.drawable.ic_farsi,
            languageCode = "fa",
            country = "IR",
            isRtl = true
        ),
        LanguageModel(
            title = "Italiano",
            image = R.drawable.ic_italian,
            languageCode = "it",
            country = "IT"
        )
    )

    fun getCurrentAppLanguageCountry(): String {
        return languages.find { it.languageCode == getCurrentAppLanguage() }?.getLocaleCountry()
            ?: "en"
    }

    fun getCurrentAppLanguage(): String {
        return if (!AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.getApplicationLocales()[0]?.language ?: "en"
        } else {
            "en"
        }
    }

    fun isTextMatchLanguage(
        text: String,
        languageCode: String
    ): Boolean {
        if (text.isBlank()) return false

        return when (languageCode.lowercase()) {

            // Chinese
            "zh" -> text.any {
                Character.UnicodeBlock.of(it) ==
                        Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
            }

            // Hindi
            "hi" -> text.any {
                Character.UnicodeBlock.of(it) ==
                        Character.UnicodeBlock.DEVANAGARI
            }

            // Arabic
            "ar" -> text.any {
                Character.UnicodeBlock.of(it) ==
                        Character.UnicodeBlock.ARABIC
            }

            // Bengali
            "bn" -> text.any {
                Character.UnicodeBlock.of(it) ==
                        Character.UnicodeBlock.BENGALI
            }

            // Japanese
            "ja" -> text.any {
                val block = Character.UnicodeBlock.of(it)
                block == Character.UnicodeBlock.HIRAGANA ||
                        block == Character.UnicodeBlock.KATAKANA ||
                        block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
            }

            // Persian (Farsi)
            "fa" -> text.any {
                Character.UnicodeBlock.of(it) ==
                        Character.UnicodeBlock.ARABIC
            }

            // Punjabi
            "pa" -> text.any {
                val block = Character.UnicodeBlock.of(it)
                block == Character.UnicodeBlock.GURMUKHI ||
                        block == Character.UnicodeBlock.ARABIC // Punjabi Pakistan
            }

            // Latin languages (heuristic)
            "en", "fr", "es", "pt", "de", "it", "tr", "id", "sw" -> {
                text.none {
                    val block = Character.UnicodeBlock.of(it)
                    block == Character.UnicodeBlock.ARABIC ||
                            block == Character.UnicodeBlock.DEVANAGARI ||
                            block == Character.UnicodeBlock.BENGALI ||
                            block == Character.UnicodeBlock.HIRAGANA ||
                            block == Character.UnicodeBlock.KATAKANA ||
                            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
                            block == Character.UnicodeBlock.GURMUKHI
                }
            }

            else -> true
        }
    }
}



