package com.makhzooni.app.security

import android.content.Context
import android.provider.Settings
import android.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.security.MessageDigest

object ActivationManager {

    private const val PREFS_NAME = "makhzooni_activation"
    private const val LICENSE_KEY = "saved_license"
    private const val APP_ID = "com.makhzooni.app"

    // يجب تغيير هذا المفتاح قبل توزيع التطبيق.
    // وجوده داخل التطبيق يعني أن الحماية المحلية ليست مطلقة.
    private const val ACTIVATION_SECRET =
        "CHANGE_THIS_SECRET_BEFORE_RELEASE_2026"

    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: ""
    }

    /**
     * التحقق من رمز التفعيل المرتبط بالجهاز.
     */
    fun activate(
        context: Context,
        licenseCode: String
    ): Boolean {

        if (!verifyLicense(context, licenseCode)) {
            return false
        }

        return context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(LICENSE_KEY, licenseCode.trim())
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
     * التحقق من الرمز.
     */
    private fun verifyLicense(
        context: Context,
        licenseCode: String
    ): Boolean {

        return try {

            val deviceId = getDeviceId(context)

            if (deviceId.isBlank()) return false
            if (licenseCode.isBlank()) return false

            val signedData = "$APP_ID|$deviceId"

            val mac = Mac.getInstance("HmacSHA256")

            val secretKey = SecretKeySpec(
                ACTIVATION_SECRET.toByteArray(Charsets.UTF_8),
                "HmacSHA256"
            )

            mac.init(secretKey)

            val expectedBytes = mac.doFinal(
                signedData.toByteArray(Charsets.UTF_8)
            )

            val expectedCode = Base64.encodeToString(
                expectedBytes,
                Base64.NO_WRAP or Base64.NO_PADDING or Base64.URL_SAFE
            )

            MessageDigest.isEqual(
                expectedCode.toByteArray(Charsets.UTF_8),
                licenseCode.trim().toByteArray(Charsets.UTF_8)
            )

        } catch (e: Exception) {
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
