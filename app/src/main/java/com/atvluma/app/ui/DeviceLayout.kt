package com.atvluma.app.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

enum class LumaFormFactor { TV, PHONE, TABLET }

@Composable
fun rememberLumaFormFactor(): LumaFormFactor {
    val config = LocalConfiguration.current
    val isTelevision = (config.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
        Configuration.UI_MODE_TYPE_TELEVISION
    if (isTelevision) return LumaFormFactor.TV
    return if (config.screenWidthDp >= 600) LumaFormFactor.TABLET else LumaFormFactor.PHONE
}
