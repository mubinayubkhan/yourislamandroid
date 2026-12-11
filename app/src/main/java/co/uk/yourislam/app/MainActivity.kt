package co.uk.yourislam.app

import android.annotation.SuppressLint
import android.content.Intent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.webkit.*
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class MainActivity : AppCompatActivity() {
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var webView: WebView
    private lateinit var errorView: TextView
    private lateinit var appFrame: FrameLayout
    private lateinit var versionLabel: TextView
    private lateinit var appearanceLabel: TextView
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
        appFrame = frame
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
        frame.setBackgroundColor(android.graphics.Color.rgb(247, 244, 235))
        val webViewParams = FrameLayout.LayoutParams(-1, -1).apply {
            topMargin = dp(54)
            bottomMargin = dp(78) // reserve space for the native bottom navigation
        }
        frame.addView(webView, webViewParams)
        val errorParams = FrameLayout.LayoutParams(-1, -1).apply {
            topMargin = dp(54)
            bottomMargin = dp(78)
        }
        frame.addView(errorView, errorParams)

        val homeToolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(16), 0)
            setBackgroundColor(android.graphics.Color.rgb(18, 61, 50))
        }
        val homeButton = TextView(this).apply {
            text = "‹  Home"
            textSize = 16f
            setTextColor(android.graphics.Color.rgb(247, 244, 235))
            gravity = android.view.Gravity.CENTER_VERTICAL
            contentDescription = "Return to Home screen"
            setPadding(dp(4), 0, dp(18), 0)
            setOnClickListener { finish() }
        }
        val pageTitle = TextView(this).apply {
            text = "Local Masjid"
            textSize = 16f
            setTextColor(android.graphics.Color.rgb(197, 161, 91))
            gravity = android.view.Gravity.CENTER_VERTICAL or android.view.Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }
        homeToolbar.addView(homeButton)
        homeToolbar.addView(pageTitle)
        frame.addView(homeToolbar, FrameLayout.LayoutParams(-1, dp(54), android.view.Gravity.TOP))

        // App-owned version chip: stays visible on every website page and
        // reads the versionName from Gradle, so it updates automatically.
        versionLabel = TextView(this).apply {
            val installedVersion = try {
                packageManager.getPackageInfo(packageName, 0).versionName
            } catch (_: Exception) { null }
            text = "YourIslam v${installedVersion ?: "2.3.0"}"
            textSize = 10f
            setTextColor(android.graphics.Color.rgb(231, 239, 233))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.argb(205, 18, 61, 50))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), android.graphics.Color.argb(90, 197, 161, 91))
            }
            alpha = 0.88f
            elevation = dp(5).toFloat()
            contentDescription = "YourIslam app version ${installedVersion ?: "2.3.0"}"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        val versionParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            android.view.Gravity.BOTTOM or android.view.Gravity.END
        ).apply {
            setMargins(dp(8), dp(8), dp(12), dp(88))
        }
        frame.addView(versionLabel, versionParams)

        // Native appearance control shares the app footer row with the version chip.
        appearanceLabel = TextView(this).apply {
            text = "Appearance"
            textSize = 10f
            setTextColor(android.graphics.Color.rgb(231, 239, 233))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.argb(205, 18, 61, 50))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), android.graphics.Color.argb(150, 197, 161, 91))
            }
            alpha = 0.96f
            elevation = dp(5).toFloat()
            contentDescription = "Choose app colour scheme"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            setOnClickListener { showAppearancePicker() }
        }
        val appearanceParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            android.view.Gravity.BOTTOM or android.view.Gravity.START
        ).apply {
            setMargins(dp(12), dp(8), dp(8), dp(88))
        }
        frame.addView(appearanceLabel, appearanceParams)

        // Native bottom navigation shared with the Home dashboard.
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            setPadding(dp(8), dp(5), dp(8), dp(5))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.rgb(5, 29, 25))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), android.graphics.Color.rgb(197, 161, 91))
            }
            elevation = dp(8).toFloat()
        }
        fun navItem(icon: String, title: String, selected: Boolean, action: () -> Unit): TextView {
            return TextView(this).apply {
                text = "$icon\n$title"
                textSize = 12f
                gravity = android.view.Gravity.CENTER
                maxLines = 2
                setLineSpacing(dp(2).toFloat(), 1f)
                setTextColor(if (selected) android.graphics.Color.rgb(214, 182, 111) else android.graphics.Color.WHITE)
                if (selected) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(dp(3), dp(5), dp(3), dp(5))
                contentDescription = title
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                setOnClickListener { action() }
            }
        }
        bottomNav.addView(navItem("⌂", "Home", false) { finish() })
        bottomNav.addView(navItem("⌖", "Masjid Finder", false) {
            startActivity(Intent(this, NearbyMapActivity::class.java))
        })
        bottomNav.addView(navItem("◎", "Qibla", false) {
            startActivity(Intent(this, QiblaActivity::class.java))
        })
        bottomNav.addView(navItem("▤", "Local Masjid", true) { })
        frame.addView(bottomNav, FrameLayout.LayoutParams(-1, dp(70), android.view.Gravity.BOTTOM).apply {
            setMargins(dp(12), 0, dp(12), dp(4))
        })
        applyNativeAppearance(getSharedPreferences("yourislam_home", MODE_PRIVATE).getString("appearance", "emerald") ?: "emerald")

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

        webView.addJavascriptInterface(NearbyMapBridge(), "YourIslamApp")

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
                val savedAppearance = getSharedPreferences("yourislam_home", MODE_PRIVATE)
                    .getString("appearance", null)
                if (savedAppearance != null) {
                    applyNativeAppearance(savedAppearance)
                    val key = savedAppearance.replace("'", "")
                    webView.evaluateJavascript(
                        "(function(){try{localStorage.setItem('yi-appearance','$key');var s=document.getElementById('yi-appearance-select');if(s){s.value='$key';s.dispatchEvent(new Event('change'));}}catch(e){}})()",
                        null
                    )
                } else {
                    webView.evaluateJavascript("(function(){try{return localStorage.getItem('yi-appearance')||'emerald';}catch(e){return 'emerald';}})()") { raw ->
                        applyNativeAppearance(raw?.trim('"') ?: "emerald")
                    }
                }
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

    private fun showAppearancePicker() {
        val labels = arrayOf("Royal Emerald", "Midnight Emerald", "Classic Light", "Desert Sand", "Follow device setting")
        val keys = arrayOf("emerald", "midnight", "classic", "desert", "system")
        webView.evaluateJavascript(
            "(function(){try{return localStorage.getItem('yi-appearance')||'emerald';}catch(e){return 'emerald';}})()"
        ) { raw ->
            val current = raw?.trim('"') ?: "emerald"
            val checked = keys.indexOf(current).coerceAtLeast(0)
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Choose colour scheme")
                .setSingleChoiceItems(labels, checked) { dialog, which ->
                    val key = keys[which]
                    webView.evaluateJavascript(
                        "var s=document.getElementById('yi-appearance-select');if(s){s.value='$key';s.dispatchEvent(new Event('change'));}",
                        null
                    )
                    applyNativeAppearance(key)
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun applyNativeAppearance(selected: String) {
        getSharedPreferences("yourislam_home", MODE_PRIVATE).edit().putString("appearance", selected).apply()
        val key = if (selected == "system") {
            if ((resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES) "midnight" else "emerald"
        } else selected
        val palette = when (key) {
            "midnight" -> Triple("#101A18", "#183C35", "#D6B66F")
            "classic" -> Triple("#F8FAF7", "#356B50", "#A77D36")
            "desert" -> Triple("#F5EBDD", "#765638", "#B18A50")
            else -> Triple("#F7F4EB", "#123D32", "#C5A15B")
        }
        val ivory = android.graphics.Color.parseColor(palette.first)
        val green = android.graphics.Color.parseColor(palette.second)
        val gold = android.graphics.Color.parseColor(palette.third)
        val deep = when (key) {
            "midnight" -> android.graphics.Color.parseColor("#091B19")
            "desert" -> android.graphics.Color.parseColor("#4E3928")
            "classic" -> android.graphics.Color.parseColor("#244B39")
            else -> android.graphics.Color.parseColor("#0B2D25")
        }
        appFrame.setBackgroundColor(ivory)
        swipe.setBackgroundColor(deep)
        window.statusBarColor = deep
        window.navigationBarColor = deep
        val chipText = if (key == "midnight") android.graphics.Color.parseColor("#F0F2EC") else ivory
        listOf(versionLabel, appearanceLabel).forEach { label ->
            label.setTextColor(chipText)
            label.background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.argb(220, android.graphics.Color.red(green),
                    android.graphics.Color.green(green), android.graphics.Color.blue(green)))
                cornerRadius = dp(if (label === versionLabel) 14 else 18).toFloat()
                setStroke(dp(1), gold)
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun isAdminUrl(uri: Uri): Boolean {
        val path = (uri.path ?: "").lowercase()
        val query = (uri.query ?: "").lowercase()
        return path.split('/').any { it == "admin" || it == "administrator" || it == "wp-admin" } ||
            query.contains("admin=") || query.contains("admin_login")
    }

    private fun hideAdminLinks() {
        val logoDataUri = royalMihrabLogoDataUri()
        val js = """
          (function() {
            function applyTheme() {
              if (!document.documentElement) return;
              // Replace the website's legacy blue logo and wording with the
              // app's own Royal Emerald + antique-gold masthead identity.
              // Keep the original brand link itself so navigation still works.
              function yiInstallMenuInspector() {
                if (window.__yiMenuInspectorInstalled) return;
                window.__yiMenuInspectorInstalled = true;
                document.addEventListener('click', function(ev) {
                  var trigger = ev.target && ev.target.closest &&
                    ev.target.closest('.navbar-toggle,.navbar-toggler,.menu-toggle,button[aria-label*="menu" i],button[aria-controls],.hamburger,[data-toggle="collapse"]');
                  if (!trigger) return;
                  setTimeout(function() {
                    var candidates = Array.from(document.querySelectorAll(
                      '.navbar-collapse,.navbar-nav,#navbar,#navigation,.nav-menu,.main-menu,.menu,.navigation,[role="menu"]'
                    )).filter(function(el) {
                      return el.getClientRects().length && (el.innerText || el.textContent || '').trim();
                    });
                    var details = candidates.map(function(el) {
                      return '<!-- candidate: ' + el.tagName.toLowerCase() +
                        (el.id ? '#' + el.id : '') +
                        (el.className && typeof el.className === 'string' ? '.' + el.className.trim().replace(/\\s+/g,'.') : '') +
                        ' -->\\n' + el.outerHTML;
                    }).join('\\n\\n');
                    if (!details) {
                      var nav = Array.from(document.querySelectorAll('nav,header,[role="navigation"]'))
                        .filter(function(el){return el.getClientRects().length;});
                      details = nav.map(function(el){return el.outerHTML;}).join('\\n\\n');
                    }
                    if (window.YourIslamApp && window.YourIslamApp.captureMenuHtml) {
                      window.YourIslamApp.captureMenuHtml(details || 'No visible navigation container found.\\n' + document.body.innerHTML.slice(0,12000));
                    }
                  }, 650);
                }, true);
              }

              function yiHideUnwantedMenuItems() {
                function normalise(value) {
                  return (value || '').replace(/[\\s\\u00a0]+/g,' ').trim().toLowerCase();
                }
                function hideMenuMatches() {
                  // Also match menu destinations by URL; labels can contain icons or extra text.
                  document.querySelectorAll('a[href],button,[role="menuitem"],li,.nav-item,.menu-item').forEach(function(el) {
                    var label=normalise(el.innerText || el.textContent || el.getAttribute('aria-label'));
                    var href=normalise(el.getAttribute('href'));
                    var isAbout=/\\babout\\b/.test(label);
                    var isAdminHome=/\\badmin\\s*home\\b/.test(label) ||
                      /\\b(admin|administrator|wp-admin)\\b/.test(href);
                    var isNearby=/\\bnearby\\s+masjids?\\b/.test(label);
                    if (!isAbout && !isAdminHome && !isNearby) return;
                    var item=el.closest('li,.nav-item,.menu-item,[role="menuitem"]') || el;
                    // Only hide the matching entry, not a parent navigation container.
                    if (item && item !== document.body) {
                      item.style.setProperty('display','none','important');
                      item.setAttribute('aria-hidden','true');
                    }
                  });
                }
                hideMenuMatches();
                // Menu items are injected when the hamburger is opened on some site layouts.
                if (!window.__yiMenuFilterObserver) {
                  window.__yiMenuFilterObserver = new MutationObserver(function() { hideMenuMatches(); });
                  window.__yiMenuFilterObserver.observe(document.documentElement,{childList:true,subtree:true});
                }
                if (!window.__yiMenuFilterClickBound) {
                  window.__yiMenuFilterClickBound = true;
                  document.addEventListener('click',function(){ setTimeout(hideMenuMatches,0); setTimeout(hideMenuMatches,250); });
                }
              }
              function yiInstallHeaderLogo() {
                var brand = document.querySelector('.navbar-brand, header .brand, #header .brand, .site-header .brand') ||
                  document.querySelector('header a, #header a, .site-header a, nav.navbar a');
                if (!brand || brand.dataset.yiCustomBrand === '1') return;
                brand.replaceChildren();
                brand.dataset.yiCustomBrand = '1';
                brand.setAttribute('aria-label','Your Islam — Connect to your Masjid');
                brand.style.setProperty('display','inline-flex','important');
                brand.style.setProperty('align-items','center','important');
                brand.style.setProperty('gap','8px','important');
                brand.style.setProperty('padding','4px 8px','important');
                brand.style.setProperty('text-decoration','none','important');
                brand.style.setProperty('white-space','normal','important');

                var mark = document.createElement('img');
                mark.id = 'yi-header-brand-mark';
                mark.src = '$logoDataUri';
                mark.alt = '';
                mark.setAttribute('aria-hidden','true');
                mark.style.cssText = 'width:38px;height:40px;object-fit:contain;display:block;flex:0 0 38px;margin:0;border:0;border-radius:0;background:transparent;';
                var copy = document.createElement('span');
                copy.style.cssText = 'display:flex;flex-direction:column;justify-content:center;align-items:flex-start;line-height:1.18;min-width:0;';
                var title = document.createElement('span');
                title.textContent = 'Your Islam';
                title.id = 'yi-header-brand-title';
                title.style.cssText = 'display:block;color:#C5A15B!important;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Arial,sans-serif!important;font-size:19px!important;font-weight:600;letter-spacing:.005em;line-height:1.15;';
                var subtitle = document.createElement('span');
                subtitle.textContent = 'Connect to your Masjid';
                subtitle.id = 'yi-header-brand-subtitle';
                subtitle.style.cssText = 'display:block!important;visibility:visible!important;opacity:1!important;color:#F7F4EB!important;-webkit-text-fill-color:#F7F4EB!important;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Arial,sans-serif!important;font-size:11px!important;font-weight:400;letter-spacing:0;line-height:1.25;margin-top:2px;white-space:nowrap;';
                copy.appendChild(title);
                copy.appendChild(subtitle);
                brand.appendChild(mark);
                brand.appendChild(copy);
              }
              // User-selectable appearance. Royal Emerald remains the first-run default.
              function yiInstallAppearancePicker() {
                if (document.getElementById('yi-appearance-launcher')) return;
                var palettes = {
                  emerald:{label:'Royal Emerald',green:'#123D32',deep:'#0B2D25',soft:'#E8F0EB',gold:'#C5A15B',ivory:'#F7F4EB',paper:'#FFFEFA',ink:'#26332E',muted:'#68756F',line:'#E4E8E2',accent:'#176B55',row:'#F5F7F3',highlight:'#E8F0EB',head:'#D7E8DC',dark:false},
                  midnight:{label:'Midnight Emerald',green:'#183C35',deep:'#091B19',soft:'#29453E',gold:'#D6B66F',ivory:'#101A18',paper:'#1B2925',ink:'#F0F2EC',muted:'#B0BDB5',line:'#34443D',accent:'#A9D5C0',row:'#202F2A',highlight:'#29453E',head:'#36564A',dark:true},
                  classic:{label:'Classic Light',green:'#356B50',deep:'#244B39',soft:'#E4EEE5',gold:'#A77D36',ivory:'#F8FAF7',paper:'#FFFFFF',ink:'#26352C',muted:'#68776D',line:'#DDE6DE',accent:'#356B50',row:'#F3F7F3',highlight:'#E4EEE5',head:'#DCE9DE',dark:false},
                  desert:{label:'Desert Sand',green:'#765638',deep:'#4E3928',soft:'#F0E3D0',gold:'#B18A50',ivory:'#F5EBDD',paper:'#FFF9F0',ink:'#3C3025',muted:'#82715F',line:'#E6D8C5',accent:'#8B633D',row:'#F8F0E4',highlight:'#F0E3D0',head:'#E8D5B9',dark:false}
                };
                var saved = 'emerald';
                try { saved = localStorage.getItem('yi-appearance') || 'emerald'; } catch(e) {}
                function applyPalette(key) {
                  if (key === 'system') {
                    var dark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
                    key = dark ? 'midnight' : 'emerald';
                  }
                  var p = palettes[key] || palettes.emerald;
                  var root = document.documentElement;
                  root.dataset.yiTheme = key;
                  Object.keys({green:1,deep:1,soft:1,gold:1,ivory:1,paper:1,ink:1,muted:1,line:1}).forEach(function(k) {
                    root.style.setProperty('--yi-'+k,p[k]);
                  });
                  root.style.setProperty('--yi-accent',p.accent);
                  root.style.setProperty('--yi-header-subtitle',p.dark ? p.ink : p.ivory);
                  root.style.setProperty('--yi-row',p.row);
                  root.style.setProperty('--yi-highlight',p.highlight);
                  root.style.setProperty('--yi-head',p.head);
                  var css = document.getElementById('yi-appearance-overrides');
                  if (!css) { css=document.createElement('style'); css.id='yi-appearance-overrides'; document.head.appendChild(css); }
                  css.textContent =
                    'html,body{background:var(--yi-ivory)!important;color:var(--yi-ink)!important}' +
                    '.panel,.card,.well,.thumbnail,.list-group,.modal-content,.dropdown-menu,.popover,.prayer-times,.prayer-time,.masjid,.masjid-card,.list-group-item,a.list-group-item,.media,.media-body,.search-result,.masjid-result,.mosque-result,.result-item{background:var(--yi-paper)!important;color:var(--yi-ink)!important;border-color:var(--yi-line)!important}' +
                    '.panel *, .card *, .well *, .list-group-item *, .media-body *, .search-result *, .masjid-result *, .mosque-result *, .result-item *{color:var(--yi-ink)!important}' +
                    'header,nav.navbar,.navbar,.navbar-inverse,.navbar-default,#header,#top,.top-header,.site-header,.navbar-collapse,.collapse.in,.navbar-menu,#navbar,#navigation,.nav-menu,.main-menu,.menu,.navigation{background:linear-gradient(135deg,var(--yi-deep),var(--yi-green))!important;color:#fff!important}' +
                    '.navbar-collapse *, .navbar-nav *, .collapse.in *, .navbar-menu *, #navbar *, #navigation *, .nav-menu *, .main-menu *, .menu *, .navigation *{color:#FFFDF6!important;-webkit-text-fill-color:#FFFDF6!important}' +
                    'nav a,nav a *,header nav a,header nav a *,#menu,#menu *,#menu a,#menu a *,[id*="menu"] a,[id*="menu"] a *,[class*="menu"] a,[class*="menu"] a *{color:#FFFDF6!important;-webkit-text-fill-color:#FFFDF6!important;text-shadow:none!important}' +
                    'h1,h2,h3,h4,.page-header,.yi-board-heading{color:var(--yi-gold)!important}' +
                    'a{color:var(--yi-accent)!important}' +
                    '.panel-heading,.card-header,.panel-primary>.panel-heading,.modal-header{background:var(--yi-green)!important;color:#fff!important}' +
                    '.btn-primary,button.btn-primary,input.btn-primary{background:var(--yi-green)!important;border-color:var(--yi-green)!important}' +
                    'input,select,textarea,.form-control{background:var(--yi-paper)!important;color:var(--yi-ink)!important;border-color:var(--yi-line)!important}' +
                    'table,.table,.yi-timetable-scrollport table.yi-sticky-timetable{background:var(--yi-paper)!important;color:var(--yi-ink)!important;border-color:var(--yi-line)!important}' +
                    'table td,table td *,table th,table th *, .table td,.table td *, .table th,.table th *{color:var(--yi-ink)!important;border-color:var(--yi-line)!important}' +
                    'table thead th,.table thead th,.yi-timetable-scrollport .yi-table-head-cell{background:var(--yi-soft)!important;color:var(--yi-green)!important}' +
                    'table tbody tr:nth-child(even),.table tbody tr:nth-child(even),.yi-timetable-scrollport .yi-table-first-cell{background:var(--yi-row)!important;color:var(--yi-ink)!important}' +
                    '.yi-timetable-scrollport .yi-table-corner-cell{background:var(--yi-head)!important;color:var(--yi-green)!important}' +
                    '.yi-timetable-scrollport .yi-prayer-highlight,.yi-timetable-scrollport table.yi-sticky-timetable tbody tr td.yi-prayer-highlight,.yi-timetable-scrollport table.yi-sticky-timetable tbody tr th.yi-prayer-highlight{background:var(--yi-highlight)!important;color:var(--yi-ink)!important;-webkit-text-fill-color:var(--yi-ink)!important}' +
                    '.yi-timetable-scrollport .yi-table-head-cell.yi-prayer-highlight{background:var(--yi-head)!important;color:var(--yi-green)!important;-webkit-text-fill-color:var(--yi-green)!important}' +
                    '#yi-native-prayer-board .yi-prayer-card{background:linear-gradient(160deg,var(--yi-paper),var(--yi-soft))!important;border-color:var(--yi-line)!important}' +
                    '#yi-native-prayer-board .yi-prayer-name,#yi-native-prayer-board .yi-prayer-time{color:var(--yi-ink)!important;-webkit-text-fill-color:var(--yi-ink)!important}' +
                    '#yi-native-prayer-board .yi-prayer-name *,#yi-native-prayer-board .yi-prayer-time *{color:var(--yi-ink)!important;-webkit-text-fill-color:var(--yi-ink)!important}' +
                    '#yi-native-prayer-board .yi-clock-ring{fill:var(--yi-paper)!important;stroke:var(--yi-muted)!important}' +
                    '#yi-native-prayer-board .yi-clock-inner{stroke:var(--yi-line)!important}' +
                    '#yi-native-prayer-board .yi-clock-number{fill:var(--yi-muted)!important}' +
                    '#yi-native-prayer-board .yi-clock-hand{stroke:var(--yi-ink)!important}' +
                    '#yi-native-prayer-board .yi-clock-center{fill:var(--yi-gold)!important}' +
                    '#yi-header-brand-title{color:var(--yi-gold)!important}#yi-header-brand-subtitle{color:var(--yi-header-subtitle)!important;-webkit-text-fill-color:var(--yi-header-subtitle)!important}' +
                    '.yi-masjid-meta,.yi-masjid-meta *{color:var(--yi-gold)!important}' +
                    (p.dark ? 'body,body p,body label,body li{color:var(--yi-ink)!important} .yi-timetable-scrollport{background:var(--yi-paper)!important} body *{border-color:var(--yi-line)!important} .yi-timetable-scrollport,.yi-timetable-scrollport table.yi-sticky-timetable{border-color:var(--yi-line)!important}' : '');
                  // Repaint/reset inline timetable styles on every theme switch.
                  // Dark mode needs explicit dark cell surfaces; light palettes must
                  // remove those inline overrides and return to their CSS-variable colors.
                  var timetableCells = document.querySelectorAll('.yi-timetable-scrollport table.yi-sticky-timetable th,.yi-timetable-scrollport table.yi-sticky-timetable td');
                  timetableCells.forEach(function(cell) {
                    if (p.dark) {
                      var isHeader = cell.classList.contains('yi-table-head-cell');
                      var isFirst = cell.classList.contains('yi-table-first-cell');
                      var isHighlight = cell.classList.contains('yi-prayer-highlight');
                      var bg = isHeader ? p.head : (isHighlight ? p.highlight : (isFirst ? p.row : p.paper));
                      cell.style.setProperty('background-color',bg,'important');
                      cell.style.setProperty('color',p.ink,'important');
                      cell.style.setProperty('-webkit-text-fill-color',p.ink,'important');
                      cell.querySelectorAll('*').forEach(function(child) {
                        child.style.setProperty('color',p.ink,'important');
                        child.style.setProperty('-webkit-text-fill-color',p.ink,'important');
                      });
                    } else {
                      cell.style.removeProperty('background-color');
                      cell.style.removeProperty('color');
                      cell.style.removeProperty('-webkit-text-fill-color');
                      cell.querySelectorAll('*').forEach(function(child) {
                        child.style.removeProperty('color');
                        child.style.removeProperty('-webkit-text-fill-color');
                      });
                    }
                  });
                  var timetable = document.querySelector('.yi-timetable-scrollport');
                  if (timetable) {
                    if (p.dark) {
                      timetable.style.setProperty('background',p.paper,'important');
                      timetable.style.setProperty('border-color',p.line,'important');
                    } else {
                      timetable.style.removeProperty('background');
                      timetable.style.removeProperty('border-color');
                    }
                  }
                  document.querySelectorAll('#yi-native-prayer-board .yi-prayer-name,#yi-native-prayer-board .yi-prayer-time').forEach(function(el) {
                    el.style.setProperty('color',p.ink,'important');
                    el.style.setProperty('-webkit-text-fill-color',p.ink,'important');
                  });
                  document.querySelectorAll('.yi-timetable-scrollport .yi-prayer-highlight').forEach(function(el) {
                    var isHeading = el.classList.contains('yi-table-head-cell');
                    el.style.setProperty('background-color',isHeading ? p.head : p.highlight,'important');
                    el.style.setProperty('color',p.ink,'important');
                    el.style.setProperty('-webkit-text-fill-color',p.ink,'important');
                    el.querySelectorAll('*').forEach(function(child) {
                      child.style.setProperty('color',p.ink,'important');
                      child.style.setProperty('-webkit-text-fill-color',p.ink,'important');
                    });
                  });
                  // Compact mosque cards use separate prayer tables. Theme their
                  // Maghrib column without touching unrelated tables.
                  document.querySelectorAll('table').forEach(function(table) {
                    if (table.classList.contains('yi-sticky-timetable')) return;
                    var rows = Array.from(table.rows || []);
                    var headerIndex = rows.findIndex(function(row) {
                      var labels = Array.from(row.cells || []).map(function(cell) {
                        return (cell.innerText || cell.textContent || '').replace(/\s+/g,' ').trim().toLowerCase();
                      });
                      return labels.some(function(x){return /^fajar$|^fajr$/.test(x);}) &&
                             labels.some(function(x){return /^zuhr$|^dhuhr$/.test(x);}) &&
                             labels.some(function(x){return /^asar$|^asr$/.test(x);}) &&
                             labels.some(function(x){return /^maghrib$|^magrib$/.test(x);});
                    });
                    if (headerIndex < 0) return;
                    var header=rows[headerIndex], maghribIndex=-1;
                    Array.from(header.cells).forEach(function(cell,index) {
                      var label=(cell.innerText || cell.textContent || '').trim().toLowerCase();
                      if (/^maghrib$|^magrib$/.test(label)) maghribIndex=index;
                    });
                    if (maghribIndex < 0) return;
                    rows.slice(headerIndex).forEach(function(row,rowOffset) {
                      Array.from(row.cells || []).forEach(function(cell,index) {
                        var isHeader=row===header;
                        var isMaghrib=index===maghribIndex;
                        var bg=isHeader ? p.head : (isMaghrib ? p.highlight : (rowOffset % 2 === 0 ? p.paper : p.row));
                        cell.style.setProperty('background-color',bg,'important');
                        cell.style.setProperty('color',p.ink,'important');
                        cell.style.setProperty('-webkit-text-fill-color',p.ink,'important');
                        cell.style.setProperty('border-color',p.line,'important');
                        cell.querySelectorAll('*').forEach(function(child) {
                          child.style.setProperty('color',p.ink,'important');
                          child.style.setProperty('-webkit-text-fill-color',p.ink,'important');
                        });
                      });
                    });
                  });
                  document.querySelectorAll('.yi-timetable-scrollport .yi-table-head-cell').forEach(function(el) {
                    el.style.setProperty('background-color',p.soft,'important'); el.style.setProperty('color',p.green,'important');
                  });
                  document.querySelectorAll('.yi-timetable-scrollport .yi-table-corner-cell').forEach(function(el) {
                    el.style.setProperty('background-color',p.head,'important'); el.style.setProperty('color',p.green,'important');
                  });
                  var title=document.getElementById('yi-header-brand-title'), sub=document.getElementById('yi-header-brand-subtitle');
                  if(title) title.style.setProperty('color',p.gold,'important');
                  if(sub){sub.style.setProperty('color',p.ivory,'important');sub.style.setProperty('-webkit-text-fill-color',p.ivory,'important');}
                  var select=document.getElementById('yi-appearance-select');
                  if(select) select.value=saved;
                }
                var select=document.getElementById('yi-appearance-select');
                if (!select) {
                  select=document.createElement('select'); select.id='yi-appearance-select';
                  select.style.cssText='display:none!important';
                  [['emerald','Royal Emerald'],['midnight','Midnight Emerald'],['classic','Classic Light'],['desert','Desert Sand'],['system','Follow device setting']].forEach(function(item){
                    var option=document.createElement('option');option.value=item[0];option.textContent=item[1];select.appendChild(option);
                  });
                  select.addEventListener('change',function(){
                    saved=select.value; try{localStorage.setItem('yi-appearance',saved);}catch(e){}
                    applyPalette(saved);
                  });
                  document.body.appendChild(select);
                }
                select.value=saved;
                applyPalette(saved);
                if(window.matchMedia){
                  var mq=window.matchMedia('(prefers-color-scheme: dark)');
                  if(mq.addEventListener) mq.addEventListener('change',function(){if(saved==='system')applyPalette('system');});
                }
              }
              yiInstallAppearancePicker();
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

                  /* v2.0.6: separate mosque location/distance from the
                     primary mosque name. The DOM helper tags only the
                     supporting text element, leaving the title untouched. */
                  .yi-masjid-meta,
                  .yi-masjid-meta * {
                    display:block!important;
                    color:#D8BC7C!important;
                    font-family:Georgia,"Times New Roman",serif!important;
                    font-size:.82em!important;
                    font-style:italic!important;
                    font-weight:400!important;
                    line-height:1.25!important;
                    letter-spacing:0!important;
                    text-shadow:none!important;
                  }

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
                  h1, h2, h3, h4, .page-header, .yi-board-heading {
                    font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Arial,sans-serif!important;
                    color:var(--yi-gold)!important;
                    letter-spacing:-.015em;
                    font-weight:600;
                  }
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
                    color:var(--yi-gold)!important;
                    font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Arial,sans-serif!important;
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

                  /* v2.0.2: two-axis Jammat table with frozen headings and Date column. */
                  .yi-timetable-scrollport {
                    position:relative!important;
                    display:block!important;
                    width:100%!important;
                    max-width:100%!important;
                    max-height:min(70vh,620px)!important;
                    overflow:auto!important;
                    -webkit-overflow-scrolling:touch!important;
                    overscroll-behavior:contain;
                    touch-action:pan-x pan-y;
                    border:1px solid #DCE5DE!important;
                    border-radius:12px!important;
                    background:#FFFEFA!important;
                    box-shadow:0 2px 10px rgba(18,61,50,.06)!important;
                    scrollbar-width:thin;
                  }
                  .yi-timetable-scrollport table.yi-sticky-timetable {
                    width:max-content!important;
                    min-width:100%!important;
                    max-width:none!important;
                    margin:0!important;
                    border-collapse:separate!important;
                    border-spacing:0!important;
                    table-layout:auto!important;
                    background:#FFFEFA!important;
                  }
                  .yi-timetable-scrollport table.yi-sticky-timetable th,
                  .yi-timetable-scrollport table.yi-sticky-timetable td {
                    white-space:nowrap!important;
                    vertical-align:middle!important;
                    background-clip:padding-box!important;
                    border-right:1px solid #E4E8E2!important;
                    border-bottom:1px solid #E4E8E2!important;
                  }
                  .yi-timetable-scrollport .yi-table-head-cell {
                    position:-webkit-sticky!important;
                    position:sticky!important;
                    top:0!important;
                    z-index:20!important;
                    background:#E8F0EB!important;
                    color:#123D32!important;
                    font-weight:650!important;
                    box-shadow:0 2px 3px rgba(11,45,37,.10)!important;
                  }
                  .yi-timetable-scrollport .yi-table-first-cell {
                    position:-webkit-sticky!important;
                    position:sticky!important;
                    left:0!important;
                    z-index:12!important;
                    min-width:116px!important;
                    background:#F5F7F3!important;
                    color:#26332E!important;
                    box-shadow:2px 0 4px rgba(11,45,37,.10)!important;
                  }
                  /* v2.0.3: explicitly pin every row's first cell above horizontally scrolling cells. */
                  .yi-timetable-scrollport table.yi-sticky-timetable tr > :first-child {
                    position:-webkit-sticky!important;
                    position:sticky!important;
                    left:0!important;
                    z-index:25!important;
                    background:#F5F7F3!important;
                    background-clip:padding-box!important;
                    box-shadow:2px 0 5px rgba(11,45,37,.14)!important;
                  }
                  .yi-timetable-scrollport table.yi-sticky-timetable .yi-table-corner-cell {
                    position:-webkit-sticky!important;
                    position:sticky!important;
                    top:0!important;
                    left:0!important;
                    inset-block-start:0!important;
                    inset-inline-start:0!important;
                    z-index:1000!important;
                    background:#DDEBE1!important;
                    color:#123D32!important;
                    background-clip:padding-box!important;
                    box-shadow:2px 2px 6px rgba(11,45,37,.20)!important;
                    isolation:isolate!important;
                    transform:translateZ(0)!important;
                  }
                  /* Keep the Date/Day corner above both the frozen header row
                     and frozen first column during two-axis scrolling. */
                  .yi-timetable-scrollport table.yi-sticky-timetable thead th:first-child,
                  .yi-timetable-scrollport table.yi-sticky-timetable tr:first-child th:first-child {
                    position:-webkit-sticky!important;
                    position:sticky!important;
                    top:0!important;
                    left:0!important;
                    z-index:1000!important;
                    background:#DDEBE1!important;
                  }
                  .yi-timetable-scrollport table.yi-sticky-timetable thead th:not(:first-child),
                  .yi-timetable-scrollport table.yi-sticky-timetable tr:first-child th:not(:first-child) {
                    z-index:100!important;
                  }
                  .yi-timetable-scrollport .yi-table-head-cell,
                  .yi-timetable-scrollport .yi-table-first-cell {
                    background-image:none!important;
                  }

                  /* Key prayer-time columns use the active theme palette. */
                  .yi-timetable-scrollport .yi-prayer-highlight {
                    background:var(--yi-highlight)!important;
                    background-color:var(--yi-highlight)!important;
                    color:var(--yi-green)!important;
                  }
                  /* Keep highlighted heading cells slightly stronger than body cells. */
                  .yi-timetable-scrollport table.yi-sticky-timetable tbody tr td.yi-prayer-highlight,
                  .yi-timetable-scrollport table.yi-sticky-timetable tbody tr th.yi-prayer-highlight {
                    background:var(--yi-highlight)!important;
                    background-color:var(--yi-highlight)!important;
                    color:var(--yi-green)!important;
                  }
                  .yi-timetable-scrollport .yi-table-head-cell.yi-prayer-highlight {
                    background:var(--yi-head)!important;
                    background-color:var(--yi-head)!important;
                    color:var(--yi-green)!important;
                    font-weight:700!important;
                    box-shadow:0 2px 3px rgba(11,45,37,.12)!important;
                  }
                  .yi-timetable-scrollport:focus {
                    outline:2px solid rgba(197,161,91,.65);
                    outline-offset:2px;
                  }
                  hr { border-color:var(--yi-line)!important; }
                  img { max-width:100%; }

                  /* Masjid location/distance is supporting information,
                     visually quieter than the mosque name. */
                  .yi-masjid-meta,
                  .yi-masjid-meta * {
                    display:block!important;
                    margin-top:2px!important;
                    color:#D8BC7C!important;
                    font-family:Arial,sans-serif!important;
                    font-size:.68em!important;
                    line-height:1.2!important;
                    font-style:italic!important;
                    font-weight:400!important;
                    letter-spacing:0!important;
                    text-shadow:none!important;
                    opacity:.9!important;
                  }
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
                  /* Current navigation destination: muted gold, not a heavy block. */
                  .navbar li.active > a, .navbar li.active > a *,
                  .navbar-nav > .active > a, .navbar-nav > .active > a *,
                  .navbar-collapse li.active > a, .navbar-collapse li.active > a *,
                  .collapse.in li.active > a, .collapse.in li.active > a *,
                  nav .current-menu-item > a, nav .current_page_item > a,
                  nav a.active, nav a[aria-current="page"],
                  .navbar a.active, .navbar a[aria-current="page"] {
                    color:#D8BC7C!important;
                    background:rgba(197,161,91,.13)!important;
                    font-weight:600!important;
                    box-shadow:inset 3px 0 0 #C5A15B!important;
                  }
                  .navbar li.active > a:hover, .navbar-nav > .active > a:hover,
                  nav .current-menu-item > a:hover, nav .current_page_item > a:hover {
                    color:#E6D19F!important;
                    background:rgba(197,161,91,.18)!important;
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
                  /* v2.0 native prayer clock board: replaces the website's
                     flattened clock images with app-owned HTML and SVG. */
                  #yi-native-prayer-board {
                    width:100%; box-sizing:border-box; margin:18px auto 24px;
                    padding:0 2px; color:var(--yi-ink);
                  }
                  #yi-native-prayer-board .yi-board-heading {
                    display:flex; align-items:center; gap:10px;
                    margin:0 4px 14px; color:var(--yi-green);
                    font-size:20px; font-weight:700; letter-spacing:-.02em;
                  }
                  #yi-native-prayer-board .yi-board-heading:before {
                    content:""; display:block; width:4px; height:24px;
                    border-radius:4px; background:var(--yi-gold);
                  }
                  #yi-native-prayer-board .yi-clock-grid {
                    display:grid; grid-template-columns:repeat(2,minmax(0,1fr));
                    gap:12px; width:100%;
                  }
                  #yi-native-prayer-board .yi-prayer-card {
                    min-width:0; box-sizing:border-box; overflow:hidden;
                    padding:13px 8px 15px; text-align:center;
                    background:linear-gradient(160deg,#FFFEFA 0%,#F2F7F2 100%);
                    border:1px solid #DCE7DE; border-radius:18px;
                    box-shadow:0 4px 13px rgba(11,45,37,.075);
                  }
                  #yi-native-prayer-board .yi-clock-face {
                    display:block; width:100%; max-width:205px; height:auto;
                    margin:0 auto 8px; overflow:visible;
                  }
                  #yi-native-prayer-board .yi-prayer-name {
                    color:#123D32; font-size:clamp(17px,4.4vw,21px);
                    line-height:1.25; font-weight:650; margin:5px 0 3px;
                  }
                  #yi-native-prayer-board .yi-prayer-time {
                    color:#176B55; font-size:clamp(21px,5.1vw,26px);
                    line-height:1.25; font-weight:700; font-variant-numeric:tabular-nums;
                    letter-spacing:.015em;
                  }
                  #yi-native-prayer-board .yi-prayer-arabic {
                    fill:#168FB5; font-size:25px;
                    font-family:"Noto Naskh Arabic","Noto Sans Arabic",serif;
                    font-weight:600;
                  }
                  #yi-native-prayer-board .yi-clock-number {
                    fill:#4B5651; font-size:13px; font-family:Arial,sans-serif;
                  }
                  #yi-native-prayer-board .yi-clock-ring {
                    fill:#FFFEFA; stroke:#9EAAA5; stroke-width:5;
                  }
                  #yi-native-prayer-board .yi-clock-inner {
                    fill:none; stroke:#DCE5DF; stroke-width:1.5;
                  }
                  #yi-native-prayer-board .yi-clock-hand {
                    stroke:#202724; stroke-width:5.5; stroke-linecap:round;
                  }
                  #yi-native-prayer-board .yi-clock-center { fill:#C5A15B; }
                  @media(max-width:350px) {
                    #yi-native-prayer-board .yi-clock-grid { gap:8px; }
                    #yi-native-prayer-board .yi-prayer-card { padding:9px 4px 12px; border-radius:14px; }
                    #yi-native-prayer-board .yi-clock-face { max-width:100%; }
                  }
                  @media(max-width:600px) {
                    .container, .container-fluid { padding-left:14px; padding-right:14px; }
                    .panel, .card, .well { border-radius:12px!important; }
                  }
                `;
                (document.head || document.documentElement).appendChild(style);
              }
              // Ensure selected palette rules come after the base site stylesheet.
              var appearanceOverrides=document.getElementById('yi-appearance-overrides');
              if(appearanceOverrides) (document.head || document.documentElement).appendChild(appearanceOverrides);
              document.querySelectorAll('a,button,[role="menuitem"]').forEach(function(el) {
                var label=(el.innerText||el.textContent||el.getAttribute('aria-label')||'').trim().toLowerCase();
                var href=(el.getAttribute('href')||'').toLowerCase();
                if(label==='admin'||label==='administrator'||href.split(/[?#]/)[0].split('/').some(function(part){return part==='admin'||part==='administrator'||part==='wp-admin';})||href.indexOf('wp-admin')>=0) el.style.display='none';
              });

              // Style only the city/distance line, preserving the mosque title
              // and the original inline layout.
              function yiStyleMasjidMeta() {
                var pattern = /(?:^|\n)\s*([A-Z][A-Za-z.'’ -]{1,25}\s*[-–]\s*\d+(?:\.\d+)?\s*(?:mi|mls|miles?)\b)/i;
                var roots = Array.from(document.querySelectorAll('body *')).filter(function(el) {
                  if (!el || el.closest('header, nav, .navbar, footer, table, #yi-native-prayer-board')) return false;
                  if (el.classList && el.classList.contains('yi-masjid-meta')) return false;
                  var txt = (el.innerText || '').trim();
                  return txt.indexOf('mls') >= 0 || /\bmiles?\b/i.test(txt);
                });

                function collect(node, state) {
                  if (node.nodeType === Node.TEXT_NODE) {
                    var value = node.nodeValue || '';
                    if (value) {
                      state.parts.push({node:node,start:state.text.length,end:state.text.length+value.length});
                      state.text += value;
                    }
                    return;
                  }
                  if (node.nodeType !== Node.ELEMENT_NODE) return;
                  var tag = node.tagName;
                  if (/^(SCRIPT|STYLE|NOSCRIPT|SVG)$/i.test(tag)) return;
                  if (tag === 'BR') { state.text += '\n'; return; }
                  var block = /^(DIV|P|LI|H1|H2|H3|H4|H5|H6|SECTION|ARTICLE)$/i.test(tag);
                  if (block && state.text && !state.text.endsWith('\n')) state.text += '\n';
                  Array.from(node.childNodes).forEach(function(child) { collect(child,state); });
                  if (block && !state.text.endsWith('\n')) state.text += '\n';
                }

                // Prefer the smallest element that contains the complete location line.
                roots.sort(function(a,b) {
                  return (a.innerText || '').length - (b.innerText || '').length;
                });
                roots.forEach(function(root) {
                  if (root.querySelector('.yi-masjid-meta')) return;
                  var state = {text:'',parts:[]};
                  collect(root,state);
                  var match = pattern.exec(state.text);
                  if (!match) return;
                  var phrase = match[1];
                  var phraseStart = match.index + match[0].lastIndexOf(phrase);
                  var phraseEnd = phraseStart + phrase.length;
                  var first = state.parts.find(function(p) { return phraseStart >= p.start && phraseStart < p.end; });
                  var last = state.parts.find(function(p) { return phraseEnd > p.start && phraseEnd <= p.end; });
                  if (!first || !last) return;

                  var range = document.createRange();
                  range.setStart(first.node,phraseStart-first.start);
                  range.setEnd(last.node,phraseEnd-last.start);
                  var wrapper = document.createElement('span');
                  wrapper.className = 'yi-masjid-meta';
                  try {
                    wrapper.appendChild(range.extractContents());
                    range.insertNode(wrapper);
                    wrapper.style.setProperty('display','inline-block','important');
                    wrapper.style.setProperty('white-space','nowrap','important');
                    wrapper.style.setProperty('vertical-align','baseline','important');
                    wrapper.style.setProperty('font-family','Arial,sans-serif','important');
                    wrapper.style.setProperty('font-size','.72em','important');
                    wrapper.style.setProperty('font-style','italic','important');
                    wrapper.style.setProperty('font-weight','400','important');
                    wrapper.style.setProperty('color','#D8BC7C','important');
                    wrapper.style.setProperty('line-height','inherit','important');
                    wrapper.style.setProperty('margin','0','important');
                    wrapper.querySelectorAll('*').forEach(function(child) {
                      child.style.setProperty('display','inline','important');
                      child.style.setProperty('white-space','nowrap','important');
                      child.style.setProperty('font-family','Arial,sans-serif','important');
                      child.style.setProperty('font-size','inherit','important');
                      child.style.setProperty('font-style','italic','important');
                      child.style.setProperty('font-weight','400','important');
                      child.style.setProperty('color','#D8BC7C','important');
                    });
                    wrapper.querySelectorAll('br').forEach(function(br) {
                      br.style.setProperty('display','none','important');
                    });
                  } catch (error) {}
                });
              }
              yiStyleMasjidMeta();

              // Explicitly reinforce the Date header's two-axis sticky position.
              // Inline styles avoid site rules or table-header defaults winning
              // the cascade in Android System WebView.
              function yiPinTimetableCorner() {
                document.querySelectorAll('.yi-timetable-scrollport table.yi-sticky-timetable').forEach(function(table) {
                  var head = table.tHead && table.tHead.rows.length
                    ? table.tHead.rows[0] : table.rows[0];
                  if (!head || !head.cells || !head.cells.length) return;
                  var corner = head.cells[0];
                  corner.classList.add('yi-table-head-cell','yi-table-first-cell','yi-table-corner-cell');
                  corner.style.setProperty('position','-webkit-sticky','important');
                  corner.style.setProperty('position','sticky','important');
                  corner.style.setProperty('top','0px','important');
                  corner.style.setProperty('left','0px','important');
                  corner.style.setProperty('z-index','1000','important');
                  corner.style.setProperty('background',getComputedStyle(document.documentElement).getPropertyValue('--yi-head').trim() || '#DDEBE1','important');
                  corner.style.setProperty('background-clip','padding-box','important');
                  corner.style.setProperty('transform','translateZ(0)','important');
                  corner.style.setProperty('box-shadow','2px 2px 6px rgba(11,45,37,.20)','important');
                  Array.from(head.cells).slice(1).forEach(function(cell) {
                    cell.style.setProperty('position','-webkit-sticky','important');
                    cell.style.setProperty('position','sticky','important');
                    cell.style.setProperty('top','0px','important');
                    cell.style.setProperty('z-index','100','important');
                  });
                });
              }
              yiPinTimetableCorner();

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
              function yiHideCopyrightFooter() {
                var candidates = Array.from(document.querySelectorAll('footer,#footer,.footer,.site-footer,[class*="footer"]'));
                // Some versions of the site use a plain grey container rather than a semantic footer.
                Array.from(document.querySelectorAll('body *')).forEach(function(el) {
                  if (el.children.length > 8) return;
                  var text = (el.innerText || el.textContent || '').toLowerCase();
                  if (text.includes('copyright') && text.includes('yourislam') &&
                      (text.includes('terms & conditions') || text.includes('coded with'))) {
                    var parent = el;
                    for (var depth = 0; parent && depth < 5; depth++, parent = parent.parentElement) {
                      if (/footer/i.test((parent.tagName || '') + ' ' + (parent.id || '') + ' ' + (parent.className || ''))) {
                        candidates.push(parent);
                        break;
                      }
                      var parentText = (parent.innerText || parent.textContent || '').toLowerCase();
                      if (parentText.includes('copyright') && parentText.includes('yourislam') &&
                          parentText.includes('terms & conditions') && parentText.includes('coded with')) {
                        candidates.push(parent);
                        break;
                      }
                    }
                  }
                });
                candidates.forEach(function(el) {
                  if (!el || el.dataset.yiCopyrightHidden === '1') return;
                  el.style.setProperty('display','none','important');
                  el.style.setProperty('visibility','hidden','important');
                  el.style.setProperty('height','0','important');
                  el.style.setProperty('min-height','0','important');
                  el.style.setProperty('margin','0','important');
                  el.style.setProperty('padding','0','important');
                  el.dataset.yiCopyrightHidden = '1';
                });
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

              // YourIslam v2.0: read the live prayer labels and times from the
              // website DOM, then render our own scalable HTML/SVG clock board.
              // The original website remains the source of truth for all timings.
              function yiCanonicalPrayer(text) {
                var s = (text || '').toLowerCase();
                if (/jumma|jumu/.test(s)) return {key:'jumma', name:'Jumma', arabic:'الجمعة'};
                if (/maghrib|magrib/.test(s)) return {key:'maghrib', name:'Maghrib', arabic:'المغرب'};
                if (/fajar|fajr/.test(s)) return {key:'fajar', name:'Fajar', arabic:'الفجر'};
                if (/zuhr|zuh[u]?r|dhuhr/.test(s)) return {key:'zuhr', name:'Zuhr', arabic:'الظهر'};
                if (/asar|asr/.test(s)) return {key:'asar', name:'Asar', arabic:'العصر'};
                if (/esha|isha/.test(s)) return {key:'esha', name:'Esha', arabic:'العشاء'};
                return null;
              }
              function yiCreateSvgElement(tag, attrs, textValue) {
                var el = document.createElementNS('http://www.w3.org/2000/svg', tag);
                Object.keys(attrs || {}).forEach(function(k){ el.setAttribute(k, attrs[k]); });
                if (textValue !== undefined) el.textContent = textValue;
                return el;
              }
              function yiBuildClockFace(prayer, time) {
                var parts = time.split(':');
                var hour = Number(parts[0]) % 12, minute = Number(parts[1]);
                var svg = yiCreateSvgElement('svg', {
                  viewBox:'0 0 240 240', class:'yi-clock-face',
                  role:'img', 'aria-label':prayer.name + ' prayer time ' + time
                });
                svg.appendChild(yiCreateSvgElement('circle',{cx:120,cy:120,r:108,class:'yi-clock-ring'}));
                svg.appendChild(yiCreateSvgElement('circle',{cx:120,cy:120,r:101,class:'yi-clock-inner'}));
                for (var n=1;n<=12;n++) {
                  var angle=(n*30-90)*Math.PI/180;
                  var x=120+Math.cos(angle)*84, y=120+Math.sin(angle)*84+5;
                  svg.appendChild(yiCreateSvgElement('text',{
                    x:x.toFixed(1),y:y.toFixed(1),'text-anchor':'middle',
                    class:'yi-clock-number'
                  },String(n)));
                }
                svg.appendChild(yiCreateSvgElement('text',{
                  x:120,y:91,'text-anchor':'middle',class:'yi-prayer-arabic'
                },prayer.arabic));
                var minuteAngle=(minute*6-90)*Math.PI/180;
                var hourAngle=((hour*30+minute*.5)-90)*Math.PI/180;
                svg.appendChild(yiCreateSvgElement('line',{
                  x1:120,y1:120,
                  x2:(120+Math.cos(hourAngle)*49).toFixed(1),
                  y2:(120+Math.sin(hourAngle)*49).toFixed(1),
                  class:'yi-clock-hand','stroke-width':'7'
                }));
                svg.appendChild(yiCreateSvgElement('line',{
                  x1:120,y1:120,
                  x2:(120+Math.cos(minuteAngle)*70).toFixed(1),
                  y2:(120+Math.sin(minuteAngle)*70).toFixed(1),
                  class:'yi-clock-hand'
                }));
                svg.appendChild(yiCreateSvgElement('circle',{cx:120,cy:120,r:5,class:'yi-clock-center'}));
                return svg;
              }
              function yiCollectPrayerCards() {
                var found = {};
                var mediaNodes = document.querySelectorAll('img,svg,canvas');
                mediaNodes.forEach(function(media) {
                  var rect=media.getBoundingClientRect();
                  if (rect.width<105 || rect.height<105 || rect.width/rect.height<.68 || rect.width/rect.height>1.35) return;
                  var node=media.parentElement, chosen=null, prayer=null, time=null;
                  for (var depth=0; node && depth<7; depth++, node=node.parentElement) {
                    var txt=(node.innerText || node.textContent || '') + ' ' +
                      (media.getAttribute('alt') || '') + ' ' + (media.getAttribute('title') || '');
                    var p=yiCanonicalPrayer(txt);
                    var tm=txt.match(/\b([01]?\d|2[0-3]):([0-5]\d)\b/);
                    if (p && tm) {
                      var mediaCount=node.querySelectorAll('img,svg,canvas').length;
                      if (mediaCount<=1) { chosen=node; prayer=p; time=tm[1].padStart(2,'0')+':'+tm[2]; break; }
                    }
                  }
                  if (chosen && !found[prayer.key]) {
                    found[prayer.key]={prayer:prayer,time:time,source:chosen};
                  }
                });
                return Object.keys(found).map(function(k){return found[k];});
              }
              function yiFindClockRegion(cards) {
                if (!cards.length) return null;
                var ancestor=cards[0].source;
                while (ancestor && ancestor!==document.body) {
                  var containsAll=cards.every(function(c){return ancestor.contains(c.source);});
                  if (containsAll) return ancestor;
                  ancestor=ancestor.parentElement;
                }
                return null;
              }
              function yiRemoveEmptyGreenBlockBefore(region) {
                if (!region || !region.parentElement) return;
                var sibling=region.previousElementSibling;
                for (var i=0; sibling && i<3; i++) {
                  var r=sibling.getBoundingClientRect();
                  var txt=(sibling.innerText || sibling.textContent || '').trim();
                  var hasControls=sibling.querySelector('a,button,input,select,textarea,img,svg,canvas,iframe');
                  var bg=getComputedStyle(sibling).backgroundColor;
                  if (!txt && !hasControls && r.width>window.innerWidth*.7 && r.height>30 && r.height<240 && isDarkGreen(bg)) {
                    sibling.style.setProperty('display','none','important');
                    sibling.style.setProperty('height','0','important');
                    sibling.style.setProperty('margin','0','important');
                    sibling.style.setProperty('padding','0','important');
                    sibling=sibling.previousElementSibling;
                  } else break;
                }
              }
              function yiRenderNativePrayerBoard() {
                if (document.getElementById('yi-native-prayer-board')) return;
                var cards=yiCollectPrayerCards();
                // Fail safely: don't replace the original clock board unless
                // we can confidently read at least four distinct live timings.
                if (cards.length<4) return;
                var region=yiFindClockRegion(cards);
                if (!region || !region.parentElement || region===document.body) return;
                if (region.querySelector('a,button,input,select,textarea,form')) return;
                var text=(region.innerText || region.textContent || '').trim();
                if (text.length>700) return;

                var board=document.createElement('section');
                board.id='yi-native-prayer-board';
                board.setAttribute('aria-label','Prayer times');
                var heading=document.createElement('h2');
                heading.className='yi-board-heading';
                heading.textContent='Prayer times';
                board.appendChild(heading);
                var grid=document.createElement('div');
                grid.className='yi-clock-grid';
                cards.sort(function(a,b) {
                  var order=['fajar','zuhr','asar','maghrib','esha','jumma'];
                  return order.indexOf(a.prayer.key)-order.indexOf(b.prayer.key);
                });
                cards.forEach(function(item) {
                  var card=document.createElement('article');
                  card.className='yi-prayer-card';
                  card.appendChild(yiBuildClockFace(item.prayer,item.time));
                  var name=document.createElement('div');
                  name.className='yi-prayer-name';
                  name.textContent=item.prayer.name;
                  var time=document.createElement('div');
                  time.className='yi-prayer-time';
                  time.textContent=item.time;
                  card.appendChild(name);
                  card.appendChild(time);
                  grid.appendChild(card);
                });
                board.appendChild(grid);
                region.parentElement.insertBefore(board,region);
                // Hide only the original clock-card elements after the
                // replacement has been created successfully.
                cards.forEach(function(item) {
                  item.source.style.setProperty('display','none','important');
                });
                region.style.setProperty('display','none','important');
                yiRemoveEmptyGreenBlockBefore(board);
                board.dataset.yiReady='1';
              }
              // Find only the Masjid Jamat timetable by its Date/day column
              // plus several prayer-time headings. Other site tables are untouched.
              function yiInstallStickyJamatTable() {
                var tables = Array.from(document.querySelectorAll('table'));
                var candidate = null;
                var bestScore = 0;
                tables.forEach(function(table) {
                  if (table.classList.contains('yi-sticky-timetable')) return;
                  var rows = Array.from(table.rows || []);
                  if (rows.length < 4) return;
                  var headRow = (table.tHead && table.tHead.rows.length)
                    ? table.tHead.rows[0] : rows[0];
                  if (!headRow || !headRow.cells || headRow.cells.length < 4) return;
                  var headers = Array.from(headRow.cells).map(function(cell) {
                    return (cell.innerText || cell.textContent || '').replace(/\\s+/g,' ').trim().toLowerCase();
                  });
                  var firstHeader = headers[0] || '';
                  if (!/date|day/.test(firstHeader)) return;
                  var combined = headers.join(' ');
                  var markers = ['fajar','fajr','sunrise','zawal','zuhr','dhuhr','asar','asr','maghrib','esha','isha','jumma'];
                  var score = markers.filter(function(word) { return combined.indexOf(word) >= 0; }).length;
                  if (score >= 3 && score > bestScore) {
                    candidate = {table:table, header:headRow};
                    bestScore = score;
                  }
                });
                if (!candidate) return;

                var table = candidate.table;
                var shell = table.closest('.table-responsive');
                if (!shell) {
                  var parent = table.parentElement;
                  if (parent && parent !== document.body && parent !== document.documentElement) {
                    var style = getComputedStyle(parent);
                    if ((style.overflowX === 'auto' || style.overflowX === 'scroll' ||
                         style.overflowY === 'auto' || style.overflowY === 'scroll') &&
                        parent.clientWidth > 0) shell = parent;
                  }
                }
                if (!shell) {
                  shell = document.createElement('div');
                  table.parentNode.insertBefore(shell, table);
                  shell.appendChild(table);
                }
                shell.classList.add('yi-timetable-scrollport');
                shell.setAttribute('role','region');
                shell.setAttribute('aria-label','Masjid Jamat Times timetable');
                shell.setAttribute('tabindex','0');
                table.classList.add('yi-sticky-timetable');

                var header = candidate.header;
                var highlightedColumns = [];
                var highlightMatchers = [
                  { re:/\bfajar\s*start\b/, name:'fajar-start' },
                  { re:/\bzuhr\s*start\b|\bdhuhr\s*start\b/, name:'zuhr-start' },
                  { re:/\basar\s*start\b|\basr\s*start\b/, name:'asar-start' },
                  { re:/\bmaghrib\b|\bmagrib\b/, name:'maghrib' },
                  { re:/\besha\s*start\b|\bisha\s*start\b/, name:'esha-start' }
                ];
                Array.from(header.cells).forEach(function(cell, index) {
                  cell.classList.add('yi-table-head-cell');
                  if (index === 0) cell.classList.add('yi-table-first-cell','yi-table-corner-cell');
                  var label=(cell.innerText || cell.textContent || '').replace(/\s+/g,' ').trim().toLowerCase();
                  if (highlightMatchers.some(function(item){ return item.re.test(label); })) {
                    highlightedColumns.push(index);
                    cell.classList.add('yi-prayer-highlight');
                  }
                });
                Array.from(table.rows).forEach(function(row, rowIndex) {
                  if (row.cells && row.cells.length) {
                    row.cells[0].classList.add('yi-table-first-cell');
                    if (row === header) row.cells[0].classList.add('yi-table-head-cell','yi-table-corner-cell');
                    highlightedColumns.forEach(function(columnIndex) {
                      if (row.cells[columnIndex]) {
                        var highlightedCell = row.cells[columnIndex];
                        highlightedCell.classList.add('yi-prayer-highlight');
                        var paletteRoot = getComputedStyle(document.documentElement);
                        highlightedCell.style.setProperty('background-color',
                          row === header
                            ? paletteRoot.getPropertyValue('--yi-head').trim()
                            : paletteRoot.getPropertyValue('--yi-highlight').trim(),'important');
                        highlightedCell.style.setProperty('color',paletteRoot.getPropertyValue('--yi-ink').trim(),'important');
                        highlightedCell.style.setProperty('-webkit-text-fill-color',paletteRoot.getPropertyValue('--yi-ink').trim(),'important');
                        highlightedCell.querySelectorAll('*').forEach(function(child) {
                          child.style.setProperty('color',paletteRoot.getPropertyValue('--yi-ink').trim(),'important');
                          child.style.setProperty('-webkit-text-fill-color',paletteRoot.getPropertyValue('--yi-ink').trim(),'important');
                        });
                      }
                    });
                  }
                });
                // Keep the table's natural column widths; the wrapper handles both axes.
                table.style.setProperty('width','max-content','important');
                table.style.setProperty('min-width','100%','important');
                table.style.setProperty('border-collapse','separate','important');
                shell.dataset.yiStickyReady = '1';
              }

              yiHideCopyrightFooter();
              hideBlankGreenSpacer();
              yiRenderNativePrayerBoard();
              yiInstallStickyJamatTable();
              yiPinTimetableCorner();
              yiStyleMasjidMeta();
              yiInstallHeaderLogo();
              yiInstallMenuInspector();\n               yiHideUnwantedMenuItems();
            }
            applyTheme();
            setTimeout(function(){ applyTheme(); }, 500);
            setTimeout(function(){ applyTheme(); }, 1400);
            if(!window.__yourIslamThemeObserver) {
              var yiMutationTimer = null;
              window.__yourIslamThemeObserver=new MutationObserver(function(records) {
                var relevant = records.some(function(record) {
                  var target=record.target;
                  if (target && target.nodeType!==1) target=target.parentElement;
                  return !(target && target.closest && target.closest('style,script'));
                });
                if (!relevant) return;
                if (yiMutationTimer) clearTimeout(yiMutationTimer);
                yiMutationTimer=setTimeout(function() {
                  yiMutationTimer=null;
                  applyTheme();
                },350);
              });
              window.__yourIslamThemeObserver.observe(document.documentElement,{childList:true,subtree:true});
            }
          })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    inner class NearbyMapBridge {
        @JavascriptInterface
        fun openNearbyMap() {
            runOnUiThread {
                startActivity(Intent(this@MainActivity, NearbyMapActivity::class.java))
            }
        }

        @JavascriptInterface
        fun captureMenuHtml(html: String) {
            runOnUiThread {
                val preview = TextView(this@MainActivity).apply {
                    text = "Menu HTML captured. Tap Copy HTML, then paste it into this chat.\\n\\n" + html.take(12000)
                    textSize = 11f
                    setTextIsSelectable(true)
                    setPadding(dp(16), dp(12), dp(16), dp(12))
                }
                val scroll = ScrollView(this@MainActivity).apply { addView(preview) }
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("YourIslam menu inspector")
                    .setView(scroll)
                    .setPositiveButton("Copy HTML") { _, _ ->
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("YourIslam menu HTML", html))
                        Toast.makeText(this@MainActivity, "Menu HTML copied. Paste it into this chat.", Toast.LENGTH_LONG).show()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
        }
    }
    private fun royalMihrabLogoDataUri(): String {
        val bitmap = BitmapFactory.decodeResource(resources, R.drawable.royal_mihrab_foreground)
            ?: return ""
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        bitmap.recycle()
        return "data:image/png;base64," + Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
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
