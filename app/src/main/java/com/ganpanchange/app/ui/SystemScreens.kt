package com.ganpanchange.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** System screens the app sends the user to (design §5 SystemActions). */
object SystemScreens {

    /** Text-to-speech settings, where a Korean voice can be added (DLG-03); app settings if a device hides it. */
    fun openTtsSettings(context: Context) {
        val tts = Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(tts)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
