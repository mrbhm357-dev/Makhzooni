package com.makhzooni.app.data

object BarcodeManager {

    /**
     * تنظيف قيمة الباركود من المسافات
     */
    fun normalizeBarcode(
        barcode: String
    ): String {
        return barcode.trim()
    }

    /**
     * التحقق من أن الباركود غير فارغ
     */
    fun isValidBarcode(
        barcode: String
    ): Boolean {
        return normalizeBarcode(barcode).isNotEmpty()
    }

    /**
     * مقارنة باركودين بعد تنظيفهما
     */
    fun areEqual(
        first: String,
        second: String
    ): Boolean {
        return normalizeBarcode(first) ==
                normalizeBarcode(second)
    }
}
