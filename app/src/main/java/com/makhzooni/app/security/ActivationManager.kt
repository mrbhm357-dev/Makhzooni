package com.makhzooni.app.security

import android.content.Context
import android.provider.Settings
import android.util.Base64
import org.json.JSONObject
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

object ActivationManager {

    private const val PREFS_NAME = "makhzooni_activation"
    private const val LICENSE_KEY = "saved_license"

    private const val APP_ID = "com.makhzooni.app"

    /*
     * سنضع المفتاح العام الحقيقي هنا بعد إنشاء مفاتيح
     * خادم التراخيص.
     */
    private const val PUBLIC_KEY = ""

    /**
     * الحصول على معرف الجهاز.
     */
    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: ""
    }

    /**
     * تفعيل التطبيق باستخدام ترخيص موقّع.
     */
    fun activate(
        context: Context,
        licenseJson: String
    ): Boolean {

        if (!verifyLicense(context, licenseJson)) {
            return false
        }

        return try {
            context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            ).edit()
                .putString(LICENSE_KEY, licenseJson)
                .commit()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * التحقق من حالة التفعيل المحفوظة.
     */
    fun isActivated(context: Context): Boolean {

        val license = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).getString(LICENSE_KEY, null) ?: return false

        return verifyLicense(context, license)
    }

    /**
     * التحقق من صحة الترخيص والتوقيع والجهاز.
     */
    private fun verifyLicense(
        context: Context,
        licenseJson: String
    ): Boolean {

        return try {

            if (PUBLIC_KEY.isBlank()) {
                return false
            }

            val json = JSONObject(licenseJson)

            val licenseId = json.getString("licenseId")
            val appId = json.getString("appId")
            val deviceId = json.getString("deviceId")
            val expiresAt = json.getLong("expiresAt")
            val signatureText = json.getString("signature")

            if (licenseId.isBlank()) return false

            if (appId != APP_ID) return false

            if (deviceId != getDeviceId(context)) return false

            if (expiresAt != 0L &&
                System.currentTimeMillis() > expiresAt
            ) {
                return false
            }

            val signedData =
                "$licenseId|$appId|$deviceId|$expiresAt"

            val publicKeyBytes = Base64.decode(
                PUBLIC_KEY
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replace("\\s".toRegex(), ""),
                Base64.DEFAULT
            )

            val publicKey = KeyFactory.getInstance("RSA")
                .generatePublic(
                    X509EncodedKeySpec(publicKeyBytes)
                )

            val verifier = Signature.getInstance("SHA256withRSA")

            verifier.initVerify(publicKey)

            verifier.update(signedData.toByteArray(Charsets.UTF_8))

            val signatureBytes = Base64.decode(
                signatureText,
                Base64.DEFAULT
            )

            verifier.verify(signatureBytes)

        } catch (e: Exception) {
            false
        }
    }

    /**
     * حذف الترخيص المحفوظ محلياً.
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
