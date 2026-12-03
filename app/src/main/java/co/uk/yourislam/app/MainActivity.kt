package co.uk.yourislam.app

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import android.webkit.*
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class MainActivity : AppCompatActivity() {
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var webView: WebView
    private lateinit var errorView: TextView
    private val homeUrl = "https://www.yourislam.co.uk/"
    private val allowedHosts = setOf("www.yourislam.co.uk", "yourislam.co.uk")

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Handle Android 15 edge-to-edge so the website doesn't sit underneath
        // the phone's status bar or cover the site's top navigation.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.rgb(18, 61, 50)
        window.navigationBarColor = android.graphics.Color.rgb(18, 61, 50)

        swipe = SwipeRefreshLayout(this).apply {
            setColorSchemeColors(android.graphics.Color.rgb(194, 160, 83))
            setBackgroundColor(android.graphics.Color.rgb(18, 61, 50))
        }
        ViewCompat.setOnApplyWindowInsetsListener(swipe) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, systemBars.top, 0, systemBars.bottom)
            insets
        }
        val frame = FrameLayout(this)
        webView = WebView(this)
        errorView = TextView(this).apply {
            text = "You're offline or the page couldn't load.\n\nTap here to try again."
            textSize = 16f
            gravity = android.view.Gravity.CENTER
            setTextColor(android.graphics.Color.rgb(35, 55, 48))
            setPadding(32, 32, 32, 32)
            visibility = View.GONE
            setOnClickListener { loadHome() }
        }
        frame.addView(webView, FrameLayout.LayoutParams(-1, -1))
        frame.addView(errorView, FrameLayout.LayoutParams(-1, -1))
        swipe.addView(frame)
        setContentView(swipe)

        // The SwipeRefreshLayout child is a FrameLayout, so explicitly check
        // the WebView's scroll position before interpreting a gesture as refresh.
        swipe.setOnChildScrollUpCallback { _, _ ->
            webView.canScrollVertically(-1)
        }
        swipe.setOnRefreshListener { webView.reload() }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            allowFileAccess = false
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val host = uri.host?.lowercase() ?: return true
                if (isAdminUrl(uri)) {
                    Toast.makeText(this@MainActivity, "Admin pages aren't available in this app.", Toast.LENGTH_SHORT).show()
                    return true
                }
                return if (uri.scheme == "https" && host in allowedHosts) {
                    false
                } else if (uri.scheme == "http" || uri.scheme == "https") {
                    try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { }
                    true
                } else true
            }
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                errorView.visibility = View.GONE
            }
            override fun onPageFinished(view: WebView, url: String) {
                swipe.isRefreshing = false
                errorView.visibility = View.GONE
                hideAdminLinks()
                CookieManager.getInstance().flush()
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) {
                    swipe.isRefreshing = false
                    errorView.visibility = View.VISIBLE
                }
            }
            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame && response.statusCode >= 500) {
                    swipe.isRefreshing = false
                    errorView.visibility = View.VISIBLE
                }
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, progress: Int) {
                if (progress >= 100) swipe.isRefreshing = false
            }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
        if (savedInstanceState == null) loadHome() else webView.restoreState(savedInstanceState)
    }

    private fun isAdminUrl(uri: Uri): Boolean {
        val path = (uri.path ?: "").lowercase()
        val query = (uri.query ?: "").lowercase()
        return path.split('/').any { it == "admin" || it == "administrator" || it == "wp-admin" } ||
            query.contains("admin=") || query.contains("admin_login")
    }

    private fun hideAdminLinks() {
        val js = """
            (function() {
              function hideAdmin() {
                document.querySelectorAll('a,button,[role="menuitem"]').forEach(function(el) {
                  var label = (el.innerText || el.textContent || el.getAttribute('aria-label') || '').trim().toLowerCase();
                  var href = (el.getAttribute('href') || '').toLowerCase();
                  if (label === 'admin' || label === 'administrator' ||
                      /(^|\\/)admin(\\/|$|\\?)/.test(href) || href.indexOf('wp-admin') >= 0) {
                    el.style.display = 'none';
                  }
                });
              }
              hideAdmin();
              new MutationObserver(hideAdmin).observe(document.documentElement, {childList:true, subtree:true});
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun loadHome() {
        errorView.visibility = View.GONE
        webView.loadUrl(homeUrl)
    }
    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }
    override fun onDestroy() {
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }
}
