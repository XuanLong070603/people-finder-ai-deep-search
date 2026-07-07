package fxc.dev.app.ui.category

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fxc.dev.app.R

enum class PeopleCategory(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int
) {
    DATING_RELATIONSHIPS(
        titleRes = R.string.main_category_dating_relationships,
        iconRes = R.drawable.img_main_category_dating
    ),
    BIZ_INVESTMENTS(
        titleRes = R.string.main_category_biz_investments,
        iconRes = R.drawable.img_main_category_biz
    ),
    EDUCATIONS_AWARDS(
        titleRes = R.string.main_category_educations_awards,
        iconRes = R.drawable.img_main_category_education
    ),
    MEDIA_COVERAGE(
        titleRes = R.string.main_category_media_coverage,
        iconRes = R.drawable.img_main_category_media
    ),
    BACKGROUND_WORK(
        titleRes = R.string.main_category_background_work,
        iconRes = R.drawable.img_main_category_background
    ),
    ONLINE_PRESENCE(
        titleRes = R.string.main_category_online_presence,
        iconRes = R.drawable.img_main_category_online
    ),
    INTERESTS_ACTIVITIES(
        titleRes = R.string.main_category_interests_activities,
        iconRes = R.drawable.img_main_category_interests
    )
}
