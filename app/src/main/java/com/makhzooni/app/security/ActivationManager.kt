package com.makhzooni.app.security

import android.content.Context
import android.provider.Settings
import android.util.Base64
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

object ActivationManager {

private const val PREFS_NAME = "makhzooni_activation"
private const val LICENSE_KEY = "saved_license"

private const val APP_ID = "com.makhzooni.app"
private const val LICENSE_PREFIX = "MAKHZOONI1"

private const val PUBLIC_KEY = """
    MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA5F7AyoRHscFY+4yD7N9K
    WZvT4nwkCGnr1zRTEcy8fMHKsYn0BdlM/TVCHHNGAz2wvaqBsOoZG8kzVaFlWsqn
    447V5M4ul5kDsDgTHjQPHb8L9fqEKV4IsBp8PApvSjQlnpPhZYzUw7Aetsk57IzH
    MBxwOwDRATmYHe6zMTBY3kzlWYXhcRrMCHXi2OaTunCtUNOcd8NiAcWz0yC96696
    vHcHiqKS6jrCXZMQwgwM4PcuSEw2vRyEyGJ9+hQRjom4s46YO3KVYSAWllXhs803
    SMBluB1mbNVpaR20mQ6ahG486aI4OURquTXEM99pSQU34+7TsgFVyZbvnqsjq7BD
    fwIDAQAB
"""

fun getDeviceId(context: Context): String {
    return Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ANDROID_ID
    ) ?: ""
}

fun activate(
    context: Context,
    licenseCode: String
): Boolean {

    val normalizedCode = licenseCode.trim()

    if (!verifyLicense(context, normalizedCode)) {
        return false
    }

    return context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    ).edit()
        .putString(LICENSE_KEY, normalizedCode)
        .commit()
}

fun isActivated(context: Context): Boolean {

    val savedCode = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    ).getString(LICENSE_KEY, null) ?: return false

    return verifyLicense(context, savedCode)
}

private fun verifyLicense(
    context: Context,
    licenseCode: String
): Boolean {

    return try {

        val deviceId = getDeviceId(context)

        if (deviceId.isBlank() || licenseCode.isBlank()) {
            return false
        }

        val parts = licenseCode.split(".")

        if (parts.size != 2) {
            return false
        }

        val decoderFlags =
            Base64.URL_SAFE or
            Base64.NO_WRAP or
            Base64.NO_PADDING

        val payloadBytes = Base64.decode(
            parts[0],
            decoderFlags
        )

        val signatureBytes = Base64.decode(
            parts[1],
            decoderFlags
        )

        val payload = String(
            payloadBytes,
            Charsets.UTF_8
        )

        val fields = payload.split("|")

        if (fields.size != 4) return false
        if (fields[0] != LICENSE_PREFIX) return false
        if (fields[1] != APP_ID) return false
        if (fields[2] != deviceId) return false
        if (fields[3].isBlank()) return false

        val publicKeyBytes = Base64.decode(
            PUBLIC_KEY.filterNot { it.isWhitespace() },
            Base64.DEFAULT
        )

        val publicKey = KeyFactory
            .getInstance("RSA")
            .generatePublic(
                X509EncodedKeySpec(publicKeyBytes)
            )

        val verifier = Signature.getInstance("SHA256withRSA")

        verifier.initVerify(publicKey)
        verifier.update(payloadBytes)

        verifier.verify(signatureBytes)

    } catch (exception: Exception) {

        false
    }
}

fun deactivate(context: Context): Boolean {

    return context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    ).edit()
        .remove(LICENSE_KEY)
        .commit()
}

}
