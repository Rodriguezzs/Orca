package com.junkfood.seal.ui.page.downloadv2

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class NeravaSearchSettings(context: Context) {
    private val prefs = context.getSharedPreferences("nerava_search", Context.MODE_PRIVATE)
    private val alias = "nerava.search.youtube"
    private fun keyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun secretKey(): SecretKey {
        val existing = keyStore().getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build())
            generateKey()
        }
    }

    fun useOfficialApi(): Boolean = prefs.getBoolean("official_api", false)
    fun setOfficialApi(value: Boolean) { prefs.edit().putBoolean("official_api", value).apply() }

    fun customProviders(): List<NeravaProvider> =
        NeravaProvider.activeProviders(prefs.getString("providers", "[]").orEmpty())

    fun openAudioEnabled(): Boolean = prefs.getBoolean("open_audio_enabled", false)
    fun setOpenAudioEnabled(value: Boolean) { prefs.edit().putBoolean("open_audio_enabled", value).apply() }

    fun saveProviders(providers: List<NeravaProvider>) {
        prefs.edit().putString("providers", NeravaProvider.toStored(providers)).apply()
    }

    fun loadYouTubeKey(): String = runCatching {
        val saved = prefs.getString("api_key", null)?.split(':') ?: return@runCatching ""
        if (saved.size != 2) return@runCatching ""
        val iv = Base64.decode(saved[0], Base64.NO_WRAP)
        val encrypted = Base64.decode(saved[1], Base64.NO_WRAP)
        val key = keyStore().getKey(alias, null) as? SecretKey ?: return@runCatching ""
        Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(doFinal(encrypted), Charsets.UTF_8)
        }
    }.getOrDefault("")

    /** Returns false if secure storage is unavailable; no plaintext fallback. */
    fun saveYouTubeKey(value: String): Boolean = runCatching {
        if (value.isBlank()) {
            prefs.edit().remove("api_key").apply()
            keyStore().deleteEntry(alias)
        } else {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val encrypted = Base64.encodeToString(cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            prefs.edit().putString("api_key", "$iv:$encrypted").apply()
        }
        true
    }.getOrDefault(false)
}
