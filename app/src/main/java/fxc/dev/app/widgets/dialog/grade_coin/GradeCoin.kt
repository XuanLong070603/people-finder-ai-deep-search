package fxc.dev.app.widgets.dialog.grade_coin

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import fxc.dev.app.R

enum class GradeCoin(
    val abbrev: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:ColorRes val color: Int
) {

    FR(
        abbrev = "FR",
        titleRes = R.string.grade_fr_title,
        descriptionRes = R.string.grade_fr_description,
        color = R.color.grade_fr
    ),

    G(
        abbrev = "G",
        titleRes = R.string.grade_g_title,
        descriptionRes = R.string.grade_g_description,
        color = R.color.grade_g
    ),

    F(
        abbrev = "F",
        titleRes = R.string.grade_f_title,
        descriptionRes = R.string.grade_f_description,
        color = R.color.grade_f
    ),

    VF(
        abbrev = "VF",
        titleRes = R.string.grade_vf_title,
        descriptionRes = R.string.grade_vf_description,
        color = R.color.grade_vf
    ),

    MS(
        abbrev = "MS",
        titleRes = R.string.grade_ms_title,
        descriptionRes = R.string.grade_ms_description,
        color = R.color.grade_ms
    ),

    NA(
        abbrev = "N/A",
        titleRes = R.string.grade_na_title,
        descriptionRes = R.string.grade_na_description,
        color = R.color.grade_na
    );

    companion object {
        fun fromAbbrev(value: String?): GradeCoin {
            if (value.isNullOrBlank()) return NA
            return entries.firstOrDefault({ it.abbrev.equals(value, ignoreCase = true) }, NA)
        }
    }
}

inline fun <T> Iterable<T>.firstOrDefault(predicate: (T) -> Boolean, default: T): T {
    for (item in this) if (predicate(item)) return item
    return default
}
