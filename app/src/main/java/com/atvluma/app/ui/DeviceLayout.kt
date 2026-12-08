package com.atvluma.app.ui

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

enum class LumaFormFactor { TV, PHONE, TABLET }

@Composable
fun rememberLumaFormFactor(): LumaFormFactor {
    val config = LocalConfiguration.current
    val context = LocalContext.current
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val managerReportsTv = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    val configReportsTv = (config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
    if (managerReportsTv || configReportsTv) return LumaFormFactor.TV
    return if (config.screenWidthDp >= 600) LumaFormFactor.TABLET else LumaFormFactor.PHONE
}
