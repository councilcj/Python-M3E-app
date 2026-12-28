package com.councilcj.pygamespike.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Keeps the GitHub token encrypted with a hardware-backed key where available. */
class Secrets(ctx: Context) {
    val encrypted: Boolean
    private val prefs: SharedPreferences = try {
        val key = MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            ctx, "pydopamine_secrets", key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        ).also { encrypted = true }
    } catch (_: Throwable) {
        encrypted = false
        ctx.getSharedPreferences("pydopamine_secrets_plain", Context.MODE_PRIVATE)
    }

    var githubToken: String
        get() = prefs.getString("gh", "") ?: ""
        set(v) { prefs.edit().putString("gh", v.trim()).apply() }
}
