package com.makhzooni.app.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest

object SecurityManager {

    private const val PREFS_NAME = "makhzooni_security"

    fun saveOwnerPin(context: Context, pin: String) {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        preferences.edit()
            .putString("owner_pin_hash", hashPin(pin))
            .apply()
    }

    fun verifyOwnerPin(context: Context, pin: String): Boolean {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val savedHash = preferences.getString("owner_pin_hash", null)

        return savedHash != null && savedHash == hashPin(pin)
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray())

        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
