package com.makhzooni.app.export

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient

object InvoicePrintManager {

    fun printInvoice(
        context: Context,
        invoiceTitle: String,
        invoiceHtml: String
    ) {
        val printManager = context.getSystemService(
            Context.PRINT_SERVICE
        ) as PrintManager

        val webView = WebView(context)

        webView.settings.javaScriptEnabled = false

        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(
                view: WebView,
                url: String
            ) {
                val printAdapter = view.createPrintDocumentAdapter(
                    invoiceTitle
                )

                printManager.print(
                    invoiceTitle,
                    printAdapter,
                    PrintAttributes.Builder().build()
                )
            }
        }

        webView.loadDataWithBaseURL(
            null,
            invoiceHtml,
            "text/HTML",
            "UTF-8",
            null
        )
    }
}
