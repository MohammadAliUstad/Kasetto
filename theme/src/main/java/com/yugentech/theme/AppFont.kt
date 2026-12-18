package com.yugentech.theme

import androidx.annotation.FontRes

/** The app's text face. One now that the font picker is gone, kept as an enum for the builder. */
enum class AppFont(@param:FontRes val regularResId: Int) {
    Google(R.font.google_sans_flex),
}
