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

// المفتاح العام فقط.
// المفتاح الخاص لإصدار التراخيص لا يوضع داخل التطبيق.
private const val PUBLIC_KEY = """
    MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAv2sss5jlGUOFaBMpvzcU
    96rk6jrr10Ep65NoXz/sMEJukZd++FegeA6JmiG4Iz7JknpF6FsRdvIoXt71TmN0
    cGsVkHHkzk4i7wyH4UpZaB2Q83M4lDnL0hOZovX+FXOpvXMLf2yFMAkr16uUzsGF
    N1UPnMdvF2/EMk2eF/XTiR5wKJN7QXAVW5DdqeSlf9P7pMwYIFCG9KpFAsLNVY78
    wr4+DkrzDjdCT02g2B8KLsUthdwmf6z+02QvOCmtYP2UH8Og83aG2RI6umuxrMw+
    /ErOxca9yZ+pt7xQNhx0BW2iKAyaz8vPrfQy+TjDjVEgigAl71709lACnW/WRzDx
    wQIDAQAB
"""

/**
 * الحصول على معرّف الجهاز.
 */
fun getDeviceId(context: Context): String {
    return Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ANDROID_ID
    ) ?: ""
}

/**
 * تفعيل التطبيق باستخدام ترخيص موقع رقمياً.
 *
 * صيغة الترخيص:
 * Base64URL(payload).Base64URL(signature)
 */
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

/**
 * التحقق من حالة التفعيل عند تشغيل التطبيق.
 */
fun isActivated(context: Context): Boolean {

    val savedCode = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    ).getString(LICENSE_KEY, null) ?: return false

    return verifyLicense(context, savedCode)
}

/**
 * التحقق من صحة الترخيص والتوقيع وربطه بالجهاز.
 */
private fun verifyLicense(
    context: Context,
    licenseCode: String
): Boolean {

    return try {

        val deviceId = getDeviceId(context)

        if (deviceId.isBlank()) return false
        if (licenseCode.isBlank()) return false

        val parts = licenseCode.split(".")

        if (parts.size != 2) return false

        val payloadBytes = Base64.decode(
            parts[0],
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        val signatureBytes = Base64.decode(
            parts[1],
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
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

/**
 * إلغاء التفعيل من الجهاز الحالي.
 */
fun deactivate(context: Context): Boolean {

    return context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    ).edit()
        .remove(LICENSE_KEY)
        .commit()
}

}
