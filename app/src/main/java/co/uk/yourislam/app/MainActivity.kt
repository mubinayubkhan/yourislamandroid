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
            function applyTheme() {
              if (!document.documentElement) return;
              if (!document.getElementById('yourislam-emerald-theme')) {
                var style = document.createElement('style');
                style.id = 'yourislam-emerald-theme';
                style.textContent = `
                  :root {
                    --yi-green:#123D32; --yi-deep:#0B2D25; --yi-soft:#E8F0EB;
                    --yi-gold:#C5A15B; --yi-ivory:#F7F4EB; --yi-paper:#FFFEFA;
                    --yi-ink:#26332E; --yi-muted:#68756F; --yi-line:#E4E8E2;
                  }
                  html, body { background:var(--yi-ivory)!important; color:var(--yi-ink)!important; }
                  body { font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Arial,sans-serif!important; -webkit-font-smoothing:antialiased; }

                  /* Keep the existing site masthead and its menu, only recolour it. */
                  header, nav.navbar, .navbar, .navbar-inverse, .navbar-default,
                  #header, #top, .top-header, .site-header {
                    background:linear-gradient(135deg,var(--yi-deep),var(--yi-green))!important;
                    border-color:rgba(197,161,91,.35)!important; color:#fff!important;
                  }
                  .navbar a, header a, #header a, .site-header a, .navbar-brand,
                  .navbar-toggle, .navbar button { color:#FFFDF6!important; }
                  .navbar-toggle, .navbar-toggler, .menu-toggle { border-color:rgba(255,255,255,.28)!important; }

                  /* Typography: don't globally recolour headings inside coloured cards. */
                  body, p, label, .control-label, li { color:var(--yi-ink); }
                  h1, h2, h3, h4, .page-header { color:var(--yi-green)!important; letter-spacing:-.01em; }
                  a { color:#176B55; } a:hover, a:focus { color:var(--yi-deep); }

                  /* Content surfaces stay light. Avoid painting entire panels green. */
                  .panel, .card, .well, .thumbnail, .list-group, .modal-content,
                  .dropdown-menu, .popover, .prayer-times, .prayer-time, .masjid, .masjid-card {
                    background:var(--yi-paper)!important; color:var(--yi-ink)!important;
                    border-color:var(--yi-line)!important; border-radius:13px!important;
                    box-shadow:0 2px 10px rgba(18,61,50,.055)!important;
                  }
                  .panel-primary, .bg-primary {
                    background:var(--yi-paper)!important; color:var(--yi-ink)!important;
                    border-color:var(--yi-line)!important;
                  }
                  .panel-heading, .card-header, .panel-primary > .panel-heading {
                    background:var(--yi-green)!important; color:#fff!important;
                    border-color:rgba(197,161,91,.45)!important;
                  }
                  .panel-heading *, .card-header *, .panel-primary > .panel-heading *,
                  .panel-heading h1, .panel-heading h2, .panel-heading h3, .panel-heading h4,
                  .card-header h1, .card-header h2, .card-header h3, .card-header h4 {
                    color:#fff!important;
                  }

                  /* Buttons: emerald primary, restrained red for destructive actions. */
                  .btn-primary, button.btn-primary, input.btn-primary {
                    background:var(--yi-green)!important; border-color:var(--yi-green)!important;
                    color:#fff!important; border-radius:10px!important;
                    box-shadow:0 2px 5px rgba(18,61,50,.12);
                  }
                  .btn-primary:hover, .btn-primary:focus { background:var(--yi-deep)!important; border-color:var(--yi-deep)!important; }
                  .btn-danger { border-radius:10px!important; background:#A94D45!important; border-color:#A94D45!important; color:#fff!important; }
                  .btn-default, .btn-secondary { border-radius:10px!important; background:#F2F4EF!important; border-color:#DCE4DD!important; color:var(--yi-green)!important; }

                  /* Inputs remain white and readable. */
                  input, select, textarea, .form-control {
                    border:1px solid #D9E1DA!important; border-radius:9px!important;
                    background:#fff!important; color:var(--yi-ink)!important; box-shadow:none!important;
                  }
                  input:focus, select:focus, textarea:focus, .form-control:focus {
                    border-color:var(--yi-gold)!important; box-shadow:0 0 0 2px rgba(197,161,91,.16)!important;
                  }

                  /* Critical contrast fix: force timetable text to dark ink, including nested spans. */
                  table, .table { background:var(--yi-paper)!important; color:var(--yi-ink)!important; border-color:var(--yi-line)!important; }
                  table td, table td *, table th, table th *, .table td, .table td *, .table th, .table th * {
                    color:var(--yi-ink)!important; border-color:var(--yi-line)!important;
                  }
                  table thead th, .table thead th {
                    background:var(--yi-soft)!important; color:var(--yi-green)!important; font-weight:600;
                  }
                  table tbody tr:nth-child(even), .table tbody tr:nth-child(even) { background:#F5F7F3!important; }
                  table tbody tr:nth-child(odd), .table tbody tr:nth-child(odd) { background:var(--yi-paper)!important; }

                  hr { border-color:var(--yi-line)!important; }
                  img { max-width:100%; }

                  /* Search-result / masjid cards: the website uses coloured
                     clickable rows with a thumbnail and text. Keep those rows
                     light so their labels remain readable. */
                  .list-group-item, a.list-group-item, .media, .media-body,
                  .search-result, .masjid-result, .mosque-result, .result-item {
                    background:var(--yi-paper)!important;
                    color:var(--yi-ink)!important;
                    border-color:var(--yi-line)!important;
                  }
                  .list-group-item *, a.list-group-item *, .media-body *,
                  .search-result *, .masjid-result *, .mosque-result *, .result-item * {
                    color:var(--yi-ink)!important;
                  }
                  /* Modern Android WebView supports :has(); use it to catch
                     image-led result links even when the site has custom classes. */
                  body a:has(img):not(.navbar a):not(header a):not(#header a):not(.site-header a) {
                    display:block;
                    background:var(--yi-paper)!important;
                    color:var(--yi-ink)!important;
                    border:1px solid var(--yi-line)!important;
                    border-radius:13px!important;
                    box-shadow:0 2px 9px rgba(18,61,50,.07)!important;
                    text-decoration:none!important;
                  }
                  body a:has(img):not(.navbar a):not(header a):not(#header a):not(.site-header a) * {
                    color:var(--yi-ink)!important;
                  }
                  /* Remove colour from empty spacer/placeholder blocks. */
                  div:empty, span:empty {
                    background-color:transparent!important;
                    box-shadow:none!important;
                  }
                  /* Ensure any Bootstrap success/info result panels don't
                     inherit a dark green fill with dark text. */
                  .panel-success, .panel-info, .panel-warning,
                  .panel-success > .panel-heading, .panel-info > .panel-heading,
                  .panel-warning > .panel-heading, .bg-success, .bg-info,
                  .list-group-item-success, .list-group-item-info,
                  .alert-success, .alert-info {
                    background:var(--yi-paper)!important;
                    color:var(--yi-ink)!important;
                    border-color:var(--yi-line)!important;
                  }
                  .panel-success *, .panel-info *, .panel-warning *,
                  .bg-success *, .bg-info *, .list-group-item-success *,
                  .list-group-item-info *, .alert-success *, .alert-info * {
                    color:var(--yi-ink)!important;
                  }
                  /* Keep the hamburger comfortably inside the right edge. */
                  .navbar-header, .navbar, header, #header, .site-header {
                    box-sizing:border-box!important;
                  }
                  .navbar-toggle, .navbar-toggler, .menu-toggle,
                  button[aria-label*="menu" i], button[aria-label*="navigation" i] {
                    margin-right:18px!important;
                    right:14px!important;
                    max-width:calc(100vw - 32px)!important;
                    box-sizing:border-box!important;
                  }

                  /* Expanded navigation is a dark emerald surface: every
                     menu label, including nested spans and list items, is ivory. */
                  .navbar-collapse, .navbar-collapse *,
                  .navbar-nav, .navbar-nav *,
                  .collapse.in, .collapse.in *,
                  .navbar-menu, .navbar-menu *,
                  #navbar, #navbar *,
                  #navigation, #navigation *,
                  .nav-menu, .nav-menu *,
                  .main-menu, .main-menu *,
                  .menu, .menu *,
                  .navigation, .navigation * {
                    color:#FFFDF6!important;
                  }
                  .navbar-collapse, .collapse.in, .navbar-menu, #navbar,
                  #navigation, .nav-menu, .main-menu, .menu, .navigation {
                    background:var(--yi-green)!important;
                  }
                  .navbar-collapse a, .navbar-nav a, .collapse.in a,
                  .navbar-menu a, #navbar a, #navigation a,
                  .nav-menu a, .main-menu a, .menu a, .navigation a {
                    color:#FFFDF6!important;
                    display:block;
                  }
                  .navbar-collapse a:hover, .navbar-nav a:hover,
                  .collapse.in a:hover, .navbar-menu a:hover,
                  #navbar a:hover, #navigation a:hover,
                  .nav-menu a:hover, .main-menu a:hover,
                  .menu a:hover, .navigation a:hover {
                    color:#FFFFFF!important;
                    background:rgba(255,255,255,.10)!important;
                  }
                  /* Restore Bootstrap hamburger bars and common menu glyphs. */
                  .navbar-toggle .icon-bar, .navbar-toggler .icon-bar,
                  .navbar-toggler-icon, .menu-toggle .icon-bar {
                    background-color:#FFFDF6!important;
                    filter:brightness(0) invert(1);
                  }
                  .modal-header { background:var(--yi-green)!important; color:#fff!important; }
                  .modal-header * { color:#fff!important; }
                  .dropdown-menu > li > a { color:var(--yi-ink)!important; }
                  .dropdown-menu > li > a:hover { background:var(--yi-soft)!important; }
                  /* Prayer clock dashboard: retain the original clock artwork and
                     timings, but present each prayer as a clean ivory card. */
                  .yi-clock-card {
                    background:linear-gradient(180deg,#FFFEFA 0%,#F5F8F4 100%)!important;
                    border:1px solid #DCE7DE!important;
                    border-radius:18px!important;
                    box-shadow:0 5px 16px rgba(11,45,37,.08)!important;
                    padding:14px 10px 16px!important;
                    margin:8px 5px 14px!important;
                    box-sizing:border-box!important;
                    color:var(--yi-ink)!important;
                    overflow:hidden!important;
                  }
                  .yi-clock-card img, .yi-clock-card svg, .yi-clock-card canvas {
                    display:block!important;
                    width:min(100%,270px)!important;
                    max-width:270px!important;
                    height:auto!important;
                    max-height:270px!important;
                    object-fit:contain!important;
                    margin:0 auto 10px!important;
                  }
                  .yi-clock-card p, .yi-clock-card span, .yi-clock-card div,
                  .yi-clock-card strong, .yi-clock-card b, .yi-clock-card label {
                    color:var(--yi-ink)!important;
                  }
                  .yi-clock-card .yi-clock-time {
                    display:block!important;
                    color:var(--yi-green)!important;
                    font-size:clamp(18px,4.8vw,23px)!important;
                    font-weight:600!important;
                    letter-spacing:.01em!important;
                    text-align:center!important;
                    margin-top:8px!important;
                  }
                  /* Keep the existing two-column clock arrangement on phones,
                     with a comfortable single-column fallback on very narrow screens. */
                  @media(max-width:360px) {
                    .yi-clock-card { padding:9px 5px 12px!important; margin:5px 2px 10px!important; }
                    .yi-clock-card img, .yi-clock-card svg, .yi-clock-card canvas {
                      max-width:100%!important; max-height:210px!important;
                    }
                  }
                  @media(max-width:600px) {
                    .container, .container-fluid { padding-left:14px; padding-right:14px; }
                    .panel, .card, .well { border-radius:12px!important; }
                  }
                `;
                (document.head || document.documentElement).appendChild(style);
              }
              document.querySelectorAll('a,button,[role="menuitem"]').forEach(function(el) {
                var label=(el.innerText||el.textContent||el.getAttribute('aria-label')||'').trim().toLowerCase();
                var href=(el.getAttribute('href')||'').toLowerCase();
                if(label==='admin'||label==='administrator'||href.split(/[?#]/)[0].split('/').some(function(part){return part==='admin'||part==='administrator'||part==='wp-admin';})||href.indexOf('wp-admin')>=0) el.style.display='none';
              });

              // Some older YourIslam cards use inline background/text colours,
              // which can outrank stylesheet selectors. Repair only genuine
              // low-contrast text by inspecting each text node's effective
              // nearest solid background.
              function luminance(rgb) {
                var m = rgb && rgb.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/i);
                if (!m) return null;
                var c = [Number(m[1]), Number(m[2]), Number(m[3])].map(function(v) {
                  v = v / 255;
                  return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
                });
                return 0.2126*c[0] + 0.7152*c[1] + 0.0722*c[2];
              }
              var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
              var textNodes = [];
              while (walker.nextNode()) {
                if (walker.currentNode.nodeValue.trim()) textNodes.push(walker.currentNode);
              }
              textNodes.forEach(function(node) {
                var el = node.parentElement;
                if (!el || /^(SCRIPT|STYLE|NOSCRIPT)$/.test(el.tagName)) return;
                var bg = null, cur = el;
                while (cur && cur !== document.documentElement) {
                  var candidate = getComputedStyle(cur).backgroundColor;
                  if (candidate && candidate !== 'transparent' && candidate !== 'rgba(0, 0, 0, 0)') {
                    bg = candidate; break;
                  }
                  cur = cur.parentElement;
                }
                if (!bg) return;
                var bgLum = luminance(bg);
                var textLum = luminance(getComputedStyle(el).color);
                if (bgLum === null || textLum === null) return;
                if (bgLum < 0.24 && textLum < 0.28) {
                  el.style.setProperty('color', '#FFFDF6', 'important');
                } else if (bgLum > 0.78 && textLum > 0.72) {
                  el.style.setProperty('color', '#26332E', 'important');
                }
              });

              // Detect the large blank dark-green reserved block above the
              // prayer clock board. Include table cells/iframes because the
              // original page may render this placeholder outside a DIV.
              function isDarkGreen(rgb) {
                var m = rgb && rgb.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/i);
                if (!m) return false;
                var r=+m[1], g=+m[2], b=+m[3];
                return g > r*1.12 && g > b*1.08 && g < 115 && r < 55 && b < 75;
              }
              function hideBlankGreenSpacer() {
                var candidates = document.querySelectorAll('div,section,article,aside,td,tr,iframe');
                candidates.forEach(function(el) {
                  if (el.dataset && el.dataset.yiSpacerChecked === '1') return;
                  if (el.closest('header,nav,.navbar,#header,.site-header,.navbar-collapse,#navbar,#navigation,.menu,.navigation,footer')) return;
                  var rect = el.getBoundingClientRect();
                  if (rect.width < window.innerWidth * 0.72 || rect.height < 42 || rect.height > 190) return;
                  var bg = getComputedStyle(el).backgroundColor;
                  if (!isDarkGreen(bg)) return;
                  if (el.querySelector('img,svg,canvas,video,input,button,select,textarea,a')) return;
                  var visibleText = Array.from(el.querySelectorAll('*')).some(function(child) {
                    if (!child.textContent || !child.textContent.trim()) return false;
                    var cs = getComputedStyle(child);
                    var cr = child.getBoundingClientRect();
                    return cs.display !== 'none' && cs.visibility !== 'hidden' &&
                           Number(cs.opacity || 1) > 0.05 && cr.width > 0 && cr.height > 0;
                  });
                  if ((el.innerText || el.textContent || '').trim() && visibleText) return;
                  // Restrict removal to the top content area, where the
                  // placeholder sits between the selected masjid and clocks.
                  if (rect.top < 120 || rect.top > window.innerHeight * 1.3) return;
                  el.style.setProperty('display','none','important');
                  if (el.dataset) el.dataset.yiSpacerChecked = '1';
                });
              }

              // Identify the original clock graphic + its prayer label/time
              // container, then add a presentation class without changing data.
              function stylePrayerClockBoard() {
                var prayerWords = /fajar|fajr|zuhr|zuh[u]?r|dhuhr|asar|asr|maghrib|magrib|esha|isha|jumma|jumu/i;
                var timePattern = /\b\d{1,2}:\d{2}\b/;
                document.querySelectorAll('img,svg,canvas').forEach(function(media) {
                  var r = media.getBoundingClientRect();
                  if (r.width < 115 || r.height < 115 || r.width / r.height < .72 || r.width / r.height > 1.28) return;
                  var node = media, chosen = null;
                  for (var depth=0; node && depth<5; depth++, node=node.parentElement) {
                    var txt = (node.innerText || node.textContent || '').trim();
                    if (prayerWords.test(txt) && timePattern.test(txt)) {
                      var mediaCount = node.querySelectorAll('img,svg,canvas').length;
                      if (mediaCount <= 1) { chosen = node; break; }
                    }
                  }
                  if (!chosen) return;
                  chosen.classList.add('yi-clock-card');
                  var labels = chosen.querySelectorAll('*');
                  labels.forEach(function(label) {
                    var t=(label.innerText || label.textContent || '').trim();
                    if (timePattern.test(t) && t.length < 24) label.classList.add('yi-clock-time');
                  });
                });
              }
              hideBlankGreenSpacer();
              stylePrayerClockBoard();
            }
            applyTheme();
            setTimeout(function(){ applyTheme(); }, 500);
            setTimeout(function(){ applyTheme(); }, 1400);
            if(!window.__yourIslamThemeObserver) {
              var yiMutationQueued = false;
              window.__yourIslamThemeObserver=new MutationObserver(function() {
                if (yiMutationQueued) return;
                yiMutationQueued = true;
                requestAnimationFrame(function() {
                  yiMutationQueued = false;
                  applyTheme();
                });
              });
              window.__yourIslamThemeObserver.observe(document.documentElement,{childList:true,subtree:true});
            }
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
