package com.example.screenshotcleaner.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object IconSwitcher {
    const val GREEN = "green"
    const val GLASS = "glass"

    private fun alias(context: Context, name: String) =
        ComponentName(context, "${context.packageName}.$name")

    fun apply(context: Context, icon: String) {
        val pm = context.packageManager
        val green = alias(context, "IconGreen")
        val glass = alias(context, "IconGlass")
        val enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        when (icon) {
            GLASS -> {
                pm.setComponentEnabledSetting(glass, enable, PackageManager.DONT_KILL_APP)
                pm.setComponentEnabledSetting(green, disable, PackageManager.DONT_KILL_APP)
            }
            else -> {
                pm.setComponentEnabledSetting(green, enable, PackageManager.DONT_KILL_APP)
                pm.setComponentEnabledSetting(glass, disable, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
