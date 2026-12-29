
package com.techvibe.quotationmaker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView

    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var pageLoaded = false

    companion object {
        private const val FILE_REQUEST_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            javaScriptCanOpenWindowsAutomatically = true
        }

        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(
                view: WebView?,
                url: String?
            ) {
                super.onPageFinished(view, url)
                pageLoaded = true
            }
        }

        webView.addJavascriptInterface(
            PrintBridge(),
            "AndroidBridge"
        )

        webView.webChromeClient = object : WebChromeClient() {

            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {

                fileCallback?.onReceiveValue(null)
                fileCallback = callback

                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }

                return try {

                    startActivityForResult(
                        Intent.createChooser(
                            intent,
                            "Select TechVibe Logo"
                        ),
                        FILE_REQUEST_CODE
                    )

                    true

                } catch (e: Exception) {

                    fileCallback?.onReceiveValue(null)
                    fileCallback = null

                    Toast.makeText(
                        this@MainActivity,
                        "Unable to open image picker.",
                        Toast.LENGTH_LONG
                    ).show()

                    false
                }
            }
        }

        setContentView(webView)

        webView.loadUrl(
            "file:///android_asset/index.html"
        )
    }

    inner class PrintBridge {

        @JavascriptInterface
        fun printQuotation() {

            runOnUiThread {

                if (!pageLoaded) {
                    Toast.makeText(
                        this@MainActivity,
                        "Please wait for quotation to load.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@runOnUiThread
                }

                webView.post {

                    try {

                        val printManager =
                            getSystemService(
                                PRINT_SERVICE
                            ) as PrintManager

                        val printAdapter =
                            webView.createPrintDocumentAdapter(
                                "TechVibe_Quotation"
                            )

                        val attributes =
                            PrintAttributes.Builder()
                                .setMediaSize(
                                    PrintAttributes.MediaSize.ISO_A4
                                )
                                .setColorMode(
                                    PrintAttributes.COLOR_MODE_COLOR
                                )
                                .setMinMargins(
                                    PrintAttributes.Margins(
                                        250, 250, 250, 250
                                    )
                                )
                                .build()

                        printManager.print(
                            "TechVibe_Quotation",
                            printAdapter,
                            attributes
                        )

                    } catch (e: Exception) {

                        Toast.makeText(
                            this@MainActivity,
                            "PDF printing failed: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (requestCode == FILE_REQUEST_CODE) {

            val result =
                if (
                    resultCode == RESULT_OK &&
                    data?.data != null
                ) {
                    arrayOf(data.data!!)
                } else {
                    null
                }

            fileCallback?.onReceiveValue(result)
            fileCallback = null
        }
    }

    override fun onBackPressed() {

        if (
            ::webView.isInitialized &&
            webView.canGoBack()
        ) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {

        if (::webView.isInitialized) {
            webView.removeJavascriptInterface(
                "AndroidBridge"
            )
            webView.destroy()
        }

        super.onDestroy()
    }
}
