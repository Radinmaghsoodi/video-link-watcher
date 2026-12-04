package ir.radindev.videolinkwatcher

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.transition.TransitionManager
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import ir.radindev.videolinkwatcher.databinding.ActivityMainBinding
import org.json.JSONArray
import org.json.JSONException
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: LinkAdapter

    private val seen = HashSet<String>()
    private val handler = Handler(Looper.getMainLooper())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var panelExpanded = false

    // Every 1.5 s: ask the page which <video> elements are playing.
    private val pollTask = object : Runnable {
        override fun run() {
            binding.webView.evaluateJavascript(JS_PLAYING_VIDEOS) { raw -> handleJsResult(raw) }
            handler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyInsets()
        setupToolbar()
        setupList()
        setupPanel()
        setupWebView()
        setupUrlBar()
        setupBackHandling()

        showHome()
    }

    // ---------------------------------------------------------------- setup

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, 0)
            // The bottom panel extends under the navigation bar, so it takes the bottom inset.
            binding.panelContent.updatePadding(bottom = maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_home -> showHome()
                R.id.action_desktop -> openUrl(getString(R.string.repo_url))
                R.id.action_how_to -> showHowTo()
                R.id.action_share_app -> shareApp()
                R.id.action_about -> showAbout()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
    }

    private fun setupList() {
        adapter = LinkAdapter(
            onCopy = ::copyLink,
            onShare = ::shareLink,
            onPrimary = ::onPrimaryAction
        )
        binding.linksList.layoutManager = LinearLayoutManager(this)
        binding.linksList.adapter = adapter
        updateList()
    }

    private fun setupPanel() {
        binding.panelHeader.setOnClickListener { setPanelExpanded(!panelExpanded) }
        binding.clearButton.setOnClickListener {
            seen.clear()
            adapter.clear()
            updateList()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val web = binding.webView
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        web.webViewClient = object : WebViewClient() {
            // Called on a background thread for every resource the page requests.
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString() ?: return null
                if (MEDIA_REGEX.containsMatchIn(url)) {
                    runOnUiThread { addLink(url, getString(R.string.source_network)) }
                }
                return null // never block: let the page load normally
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val shown = if (url == null || url.startsWith("about:") || url.startsWith("data:")) "" else url
                binding.urlInput.setText(shown)
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.progress.setProgressCompat(newProgress, true)
                binding.progress.visibility =
                    if (newProgress in 1..99) View.VISIBLE else View.GONE
            }
        }
    }

    private fun setupUrlBar() {
        binding.goButton.setOnClickListener { loadFromInput() }
        binding.urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                loadFromInput()
                true
            } else {
                false
            }
        }
    }

    private fun setupBackHandling() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    panelExpanded -> setPanelExpanded(false)
                    binding.webView.canGoBack() -> binding.webView.goBack()
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    // ------------------------------------------------------------ navigation

    private fun showHome() {
        binding.webView.loadDataWithBaseURL(
            "about:blank", HomePage.build(this), "text/html", "utf-8", null
        )
    }

    private fun loadFromInput() {
        val input = binding.urlInput.text.toString()
        if (input.isBlank()) return
        binding.webView.loadUrl(normalizeUrl(input))
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.urlInput.windowToken, 0)
        binding.urlInput.clearFocus()
    }

    private fun normalizeUrl(input: String): String {
        val t = input.trim()
        return when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains(" ") || !t.contains(".") ->
                "https://www.google.com/search?q=" + Uri.encode(t)
            else -> "https://$t"
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            toast(getString(R.string.open_failed))
        }
    }

    // ------------------------------------------------------------ detection

    private fun handleJsResult(raw: String?) {
        if (raw.isNullOrEmpty() || raw == "null") return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                addLink(arr.getString(i), getString(R.string.source_video_tag))
            }
        } catch (e: JSONException) {
            // ignore malformed result
        }
    }

    private fun addLink(url: String, source: String) {
        if (!seen.add(url)) return
        adapter.add(
            VideoLink(
                url = url,
                type = LinkClassifier.classify(url),
                source = source,
                time = timeFormat.format(Date())
            )
        )
        binding.linksList.scrollToPosition(0)
        updateList()
        if (!panelExpanded) {
            Snackbar.make(binding.root, R.string.snackbar_found, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.panel)
                .setAction(R.string.snackbar_view) { setPanelExpanded(true) }
                .show()
        }
    }

    // -------------------------------------------------------------- panel UI

    private fun updateList() {
        val count = adapter.itemCount
        binding.foundCount.text = NumberFormat.getInstance().format(count)
        binding.emptyState.visibility = if (count == 0) View.VISIBLE else View.GONE
        binding.linksList.visibility = if (count == 0) View.GONE else View.VISIBLE
    }

    private fun setPanelExpanded(expanded: Boolean) {
        panelExpanded = expanded
        TransitionManager.beginDelayedTransition(binding.root)
        val lp = binding.listArea.layoutParams
        lp.height = (resources.displayMetrics.heightPixels * 0.42f).toInt()
        binding.listArea.layoutParams = lp
        binding.listArea.visibility = if (expanded) View.VISIBLE else View.GONE
        binding.chevron.animate().rotation(if (expanded) 180f else 0f).setDuration(200).start()
    }

    // --------------------------------------------------------------- actions

    private fun copyText(text: String, message: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("video link", text))
        toast(message)
    }

    private fun copyLink(link: VideoLink) = copyText(link.url, getString(R.string.copied))

    private fun shareLink(link: VideoLink) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, link.url)
        }
        startActivity(Intent.createChooser(send, null))
    }

    private fun onPrimaryAction(link: VideoLink) {
        when (link.type) {
            LinkType.DIRECT -> downloadLink(link)
            LinkType.HLS, LinkType.DASH ->
                copyText("yt-dlp \"${link.url}\"", getString(R.string.ytdlp_copied))
            LinkType.BLOB -> toast(getString(R.string.not_downloadable))
        }
    }

    private fun downloadLink(link: VideoLink) {
        try {
            val fileName = URLUtil.guessFileName(link.url, null, "video/mp4")
            val request = DownloadManager.Request(Uri.parse(link.url))
                .addRequestHeader("User-Agent", binding.webView.settings.userAgentString)
                .addRequestHeader("Referer", binding.webView.url ?: link.url)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)

            val cookie = CookieManager.getInstance().getCookie(link.url)
            if (!cookie.isNullOrEmpty()) request.addRequestHeader("Cookie", cookie)

            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            toast(getString(R.string.download_started))
        } catch (e: Exception) {
            toast(getString(R.string.download_failed, e.message ?: "unknown"))
        }
    }

    private fun shareApp() {
        val text = getString(R.string.share_app_text, getString(R.string.repo_url))
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(send, null))
    }

    private fun showHowTo() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.howto_title)
            .setMessage(R.string.howto_body)
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun showAbout() {
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.about_title)
            .setMessage(getString(R.string.about_body, version))
            .setPositiveButton(R.string.open_github) { _, _ -> openUrl(getString(R.string.repo_url)) }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    // ------------------------------------------------------------- lifecycle

    override fun onResume() {
        super.onResume()
        binding.webView.onResume()
        handler.post(pollTask)
    }

    override fun onPause() {
        handler.removeCallbacks(pollTask)
        binding.webView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        binding.webView.destroy()
        super.onDestroy()
    }

    companion object {
        private const val POLL_INTERVAL_MS = 1500L

        private val MEDIA_REGEX =
            Regex("""\.(mp4|webm|mkv|mov|m3u8|mpd)(\?|$)""", RegexOption.IGNORE_CASE)

        private const val JS_PLAYING_VIDEOS = """
            (function () {
              var urls = [];
              document.querySelectorAll('video').forEach(function (v) {
                var s = v.currentSrc || v.src;
                if (s && !v.paused && !v.ended) urls.push(s);
              });
              return urls;
            })();
        """
    }
}
