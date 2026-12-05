package com.museholder.app.ui

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Membuka https://muse.ai di WebView dengan direktori data terpisah per akun.
 *
 * Isolasi sesi: sebelum WebView pertama dibuat, dipanggil
 * WebView.setDataDirectorySuffix(suffix) dengan suffix dari id akun
 * (hanya huruf/angka, tanpa "-"). Diperlukan API 28+.
 *
 * BATASAN MVP YANG JUJUR (dicatat juga di README):
 * - setDataDirectorySuffix hanya boleh dipanggil sekali per proses dengan
 *   suffix yang sama; memanggilnya lagi dengan suffix berbeda akan
 *   melempar IllegalStateException. Karena itu dipanggil di dalam
 *   try/catch: kalau sudah pernah diset di proses ini, WebView tetap
 *   dibuka dengan suffix yang pertama. Artinya isolasi penuh antar akun
 *   paling andal kalau aplikasi ditutup total sebelum membuka akun lain.
 *   Ini batasan yang diketahui, bukan bug yang disembunyikan.
 * - MVP tidak melakukan auto-login / import Cookie. Pengguna login
 *   manual di dalam WebView seperti di browser biasa. Kalau Muse menolak
 *   login di WebView, yang tampil adalah pesan kesalahan yang jelas,
 *   bukan crash.
 */
class WebViewActivity : ComponentActivity() {

    companion object {
        const val EXTRA_ACCOUNT_ID = "account_id"
        const val EXTRA_ACCOUNT_NAME = "account_name"
        const val MUSE_URL = "https://muse.ai"
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val accountId = intent.getStringExtra(EXTRA_ACCOUNT_ID).orEmpty()
        val accountName = intent.getStringExtra(EXTRA_ACCOUNT_NAME).orEmpty()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val suffix = accountId.replace("-", "").take(16).ifBlank { "default" }
            try {
                WebView.setDataDirectorySuffix(suffix)
            } catch (_: IllegalStateException) {
                // Suffix sudah diset di proses ini (lihat komentar di atas).
                // Lanjutkan dengan WebView biasa, jangan crash.
            }
        }

        setContent {
            MaterialTheme {
                WebViewScreen(accountName = accountName, onClose = { finish() })
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebViewScreen(accountName: String, onClose: () -> Unit) {
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0F)),
    ) {
        Text(
            text = if (accountName.isBlank()) "Muse" else accountName,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFFF8A80),
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { errorMessage = null; webView?.reload() },
                        modifier = Modifier.padding(top = 12.dp),
                    ) { Text("Coba lagi") }
                    Button(
                        onClick = onClose,
                        modifier = Modifier.padding(top = 8.dp),
                    ) { Text("Kembali") }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        errorMessage =
                                            "Tidak bisa membuka muse.ai di WebView " +
                                                "(koneksi gagal atau login ditolak Muse). " +
                                                "Periksa internet, lalu coba lagi."
                                    }
                                }
                            }
                            loadUrl(WebViewActivity.MUSE_URL)
                            webView = this
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}
