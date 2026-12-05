package com.museholder.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
 * v1.1 — perbaikan layar hitam (blank) di v1.0:
 * - WebView v1.0 tidak punya WebChromeClient: muse.ai (web app modern)
 *   tidak ke-render dan layarnya hitam polos tanpa pesan apa pun.
 *   v1.1 menambahkan WebChromeClient dengan progress loading beneran.
 * - User-Agent v1.0 masih default WebView, sehingga Muse bisa mendeteksi
 *   WebView tertanam dan tidak mengembalikan konten. v1.1 memakai
 *   User-Agent Chrome Android asli.
 * - v1.0 tidak menampilkan error yang jelas saat halaman gagal.
 *   v1.1 menampilkan URL yang gagal + kode error HTTP / WebView.
 * - v1.1 menambahkan tombol "Buka di Browser" (Intent ACTION_VIEW ke
 *   browser sistem HP) sebagai fallback kalau WebView tetap blank —
 *   login lewat browser sistem adalah jalur yang paling bisa diandalkan,
 *   karena login Meta/Google sering ditolak di WebView tertanam.
 *
 * BATASAN YANG JUJUR (dicatat juga di README):
 * - setDataDirectorySuffix hanya boleh dipanggil sekali per proses dengan
 *   suffix yang sama; memanggilnya lagi dengan suffix berbeda akan
 *   melempar IllegalStateException. Karena itu dipanggil di dalam
 *   try/catch: kalau sudah pernah diset di proses ini, WebView tetap
 *   dibuka dengan suffix yang pertama. Artinya isolasi penuh antar akun
 *   paling andal kalau aplikasi ditutup total sebelum membuka akun lain.
 * - v1.1 tidak melakukan auto-login / import Cookie. Pengguna login
 *   manual di dalam WebView seperti di browser biasa. Kalau Muse menolak
 *   login di WebView, pakai tombol "Buka di Browser".
 */
class WebViewActivity : ComponentActivity() {

    companion object {
        const val EXTRA_ACCOUNT_ID = "account_id"
        const val EXTRA_ACCOUNT_NAME = "account_name"
        const val MUSE_URL = "https://muse.ai"

        // User-Agent Chrome Android asli (Chrome 126, Juli 2024 — versi
        // yang benar-benar ada), supaya muse.ai mengembalikan halaman
        // yang sama seperti di browser Chrome HP, bukan halaman WebView.
        const val CHROME_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0.0.0 Mobile Safari/537.36"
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
    var progress by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentUrl by remember { mutableStateOf(WebViewActivity.MUSE_URL) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val context = LocalContext.current

    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }

    fun openInBrowser() {
        val url = webView?.url?.takeIf { it.isNotBlank() } ?: currentUrl
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            errorMessage = "Tidak ada browser di HP yang bisa membuka $url."
        }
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

        // Progress loading beneran (v1.1): garis di bawah header, bukan
        // spinner diam yang tidak menunjukkan apa-apa saat halaman macet.
        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress.coerceIn(0, 100)) / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Tombol aksi yang selalu terlihat (v1.1): Reload, Buka di
        // Browser (fallback), Kembali. Sebelumnya tombol reload hanya
        // muncul setelah error, dan tidak ada jalan keluar kalau layar
        // hitam tanpa error.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { errorMessage = null; webView?.reload() },
                modifier = Modifier.weight(1f),
            ) { Text("Reload") }
            OutlinedButton(
                onClick = { openInBrowser() },
                modifier = Modifier.weight(1f),
            ) { Text("Buka di Browser") }
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.weight(1f),
            ) { Text("Kembali") }
        }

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
                    Text(
                        text = "Kalau WebView tetap blank, ketuk \"Buka di Browser\" " +
                            "di atas untuk login lewat browser HP.",
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Button(
                        onClick = { errorMessage = null; webView?.reload() },
                        modifier = Modifier.padding(top = 12.dp),
                    ) { Text("Coba lagi") }
                }
            }
        } else {
            // weight(1f) memastikan Box WebView benar-benar mengisi sisa
            // layar (v1.0 memakai fillMaxSize di dalam Column tanpa
            // weight, yang berisiko terukur 0 saat Column mengukur anak).
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(true)
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode =
                                WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.userAgentString =
                                WebViewActivity.CHROME_USER_AGENT

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(
                                    view: WebView?,
                                    newProgress: Int,
                                ) {
                                    progress = newProgress
                                    if (newProgress >= 100) {
                                        isLoading = false
                                    }
                                }

                                override fun onConsoleMessage(
                                    consoleMessage: ConsoleMessage?,
                                ): Boolean {
                                    // Hanya untuk debug di logcat, tidak
                                    // ditampilkan ke UI supaya tidak spam.
                                    Log.d(
                                        "MuseHolder",
                                        "console ${consoleMessage?.messageLevel()}: " +
                                            "${consoleMessage?.message()}",
                                    )
                                    return true
                                }

                                override fun onCreateWindow(
                                    view: WebView?,
                                    isDialog: Boolean,
                                    isUserGesture: Boolean,
                                    resultMsg: android.os.Message?,
                                ): Boolean {
                                    // Login OAuth kadang membuka jendela
                                    // baru. Teruskan URL-nya ke WebView
                                    // utama supaya tetap terlihat, bukan
                                    // hilang ke jendela yang tidak tampil.
                                    val transport =
                                        resultMsg?.obj as? WebView.WebViewTransport
                                            ?: return false
                                    val popup = WebView(ctx).apply {
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                v: WebView?,
                                                request: WebResourceRequest?,
                                            ): Boolean {
                                                val url = request?.url?.toString()
                                                if (!url.isNullOrBlank()) {
                                                    webView?.loadUrl(url)
                                                }
                                                return true
                                            }
                                        }
                                    }
                                    transport.webView = popup
                                    resultMsg.sendToTarget()
                                    return true
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: android.graphics.Bitmap?,
                                ) {
                                    isLoading = true
                                    progress = 0
                                    errorMessage = null
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    progress = 100
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        val url = request.url?.toString()
                                            ?: WebViewActivity.MUSE_URL
                                        errorMessage =
                                            "Tidak bisa membuka $url di WebView " +
                                                "(kode ${error?.errorCode}: " +
                                                "${error?.description}). " +
                                                "Periksa internet, lalu ketuk Reload " +
                                                "atau Buka di Browser."
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?,
                                ) {
                                    if (request?.isForMainFrame == true &&
                                        (errorResponse?.statusCode ?: 0) >= 400
                                    ) {
                                        isLoading = false
                                        val url = request.url?.toString()
                                            ?: WebViewActivity.MUSE_URL
                                        errorMessage =
                                            "muse.ai mengembalikan error HTTP " +
                                                "${errorResponse?.statusCode} untuk $url. " +
                                                "Coba Reload, atau Buka di Browser."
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
