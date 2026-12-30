package com.junkfood.seal.ui.page.downloadv2

import android.content.Context

internal class NeravaSearchSettings(context: Context) {
    private val prefs = context.getSharedPreferences("nerava_search", Context.MODE_PRIVATE)

    fun customProviders(): List<NeravaProvider> =
        NeravaProvider.activeProviders(prefs.getString("providers", "[]").orEmpty())

    fun openAudioEnabled(): Boolean = prefs.getBoolean("open_audio_enabled", false)
    fun setOpenAudioEnabled(value: Boolean) { prefs.edit().putBoolean("open_audio_enabled", value).apply() }
    fun saveProviders(providers: List<NeravaProvider>) {
        prefs.edit().putString("providers", NeravaProvider.toStored(providers)).apply()
    }
}
