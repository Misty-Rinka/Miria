package io.github.mistyrinka.miria.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import io.github.mistyrinka.miria.core.model.BrowserPageSnapshot
import io.github.mistyrinka.miria.data.BrowserSafety
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream

class MiriaWebViewController(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var pageFinishedSignal: CompletableDeferred<Unit>? = null

    @Volatile
    var lastSnapshot: BrowserPageSnapshot? = null
        private set

    var onPageStateChanged: ((url: String, title: String) -> Unit)? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(): WebView {
        webView?.let { return it }
        val wv = WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                setSupportMultipleWindows(false)
                userAgentString = settings.userAgentString + " MiriaAgent/0.6"
            }
            // Isolated cookie session managed independently and clearable from Settings -> Browser
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val scheme = request?.url?.scheme?.lowercase()
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    onPageStateChanged?.invoke(url.orEmpty(), view?.title.orEmpty())
                    pageFinishedSignal?.complete(Unit)
                }
            }
        }
        webView = wv
        return wv
    }

    suspend fun openUrl(url: String): BrowserPageSnapshot = withContext(Dispatchers.Main) {
        val wv = getOrCreateWebView()
        val deferred = CompletableDeferred<Unit>()
        pageFinishedSignal = deferred
        wv.loadUrl(url)
        withTimeoutOrNull(12_000L) { deferred.await() }
        delay(250)
        readPage()
    }

    suspend fun readPage(): BrowserPageSnapshot = withContext(Dispatchers.Main) {
        val wv = getOrCreateWebView()
        val result = CompletableDeferred<String>()
        wv.evaluateJavascript(BrowserSafety.EXTRACTION_JS) { raw ->
            result.complete(raw ?: "{}")
        }
        val rawJson = withTimeoutOrNull(5_000L) { result.await() } ?: "{}"
        val snap = BrowserSafety.parseSnapshotJson(
            raw = rawJson,
            fallbackUrl = wv.url.orEmpty(),
            fallbackTitle = wv.title.orEmpty()
        )
        lastSnapshot = snap
        onPageStateChanged?.invoke(snap.url, snap.title)
        snap
    }

    suspend fun clickElement(elementId: Int): BrowserPageSnapshot = withContext(Dispatchers.Main) {
        val wv = getOrCreateWebView()
        val js = """(function(){var el=document.querySelector('[data-miria-id="' + $elementId + '"]');if(el){el.scrollIntoView({block:'center'});el.click();return 'ok';}return 'missing';})();"""
        val deferred = CompletableDeferred<Unit>()
        pageFinishedSignal = deferred
        wv.evaluateJavascript(js, null)
        withTimeoutOrNull(2_500L) { deferred.await() }
        delay(250)
        readPage()
    }

    suspend fun typeIntoElement(elementId: Int, text: String): BrowserPageSnapshot = withContext(Dispatchers.Main) {
        val wv = getOrCreateWebView()
        val escaped = text.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n")
        val js = """(function(){var el=document.querySelector('[data-miria-id="' + $elementId + '"]');if(!el)return 'missing';if((el.type||'').toLowerCase()==='password')return 'blocked_password';el.focus();el.value='$escaped';el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));return 'ok';})();"""
        val done = CompletableDeferred<Unit>()
        wv.evaluateJavascript(js) { done.complete(Unit) }
        withTimeoutOrNull(2_000L) { done.await() }
        delay(150)
        readPage()
    }

    suspend fun scroll(direction: String): BrowserPageSnapshot = withContext(Dispatchers.Main) {
        val wv = getOrCreateWebView()
        val delta = if (direction.equals("up", true)) -640 else 640
        val done = CompletableDeferred<Unit>()
        wv.evaluateJavascript("window.scrollBy({top:$delta,behavior:'smooth'});") { done.complete(Unit) }
        withTimeoutOrNull(1_500L) { done.await() }
        delay(250)
        readPage()
    }

    suspend fun goBack(): BrowserPageSnapshot = withContext(Dispatchers.Main) {
        val wv = getOrCreateWebView()
        if (wv.canGoBack()) {
            val deferred = CompletableDeferred<Unit>()
            pageFinishedSignal = deferred
            wv.goBack()
            withTimeoutOrNull(5_000L) { deferred.await() }
            delay(200)
        }
        readPage()
    }

    suspend fun captureScreenshotBase64(): String? = withContext(Dispatchers.Main) {
        val wv = webView ?: return@withContext null
        if (wv.width <= 0 || wv.height <= 0) return@withContext null
        runCatching {
            val bmp = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            wv.draw(canvas)
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 70, out)
            bmp.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun clearBrowsingData() {
        mainHandler.post {
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                webView?.apply {
                    clearCache(true)
                    clearHistory()
                    clearFormData()
                }
                lastSnapshot = null
            }
        }
    }

    fun closeAndReset() {
        mainHandler.post {
            runCatching {
                webView?.stopLoading()
                webView?.loadUrl("about:blank")
                lastSnapshot = null
            }
        }
    }
}
