package app.veil.browser

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.StorageController

class MainActivity : Activity() {

    private lateinit var geckoView: GeckoView
    private lateinit var urlBar: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var session: GeckoSession
    private var canGoBack = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        geckoView = findViewById(R.id.gecko)
        urlBar = findViewById(R.id.url)
        progressBar = findViewById(R.id.progress)

        val runtime = BrowserRuntime.get(this)

        // Private mode: nothing persists to disk between runs.
        session = GeckoSession(GeckoSessionSettings.Builder().usePrivateMode(true).build())

        // Workaround from Mozilla's quick-start docs (Bug 1758212).
        session.contentDelegate = object : GeckoSession.ContentDelegate {}

        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            // NOTE: this signature changes between GeckoView versions; match the javadoc if it won't compile.
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean,
            ) {
                if (url != null && !urlBar.hasFocus()) urlBar.setText(url)
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                this@MainActivity.canGoBack = canGoBack
            }
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onProgressChange(session: GeckoSession, progress: Int) {
                progressBar.progress = progress
                progressBar.visibility = if (progress in 1..99) View.VISIBLE else View.GONE
            }
        }

        session.open(runtime)
        geckoView.setSession(session)

        urlBar.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                session.loadUri(toUri(v.text.toString()))
                v.clearFocus()
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(v.windowToken, 0)
                true
            } else {
                false
            }
        }

        findViewById<Button>(R.id.wipe).setOnClickListener { wipe(runtime) }

        if (savedInstanceState == null) session.loadUri(intent?.dataString ?: HOME)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let { session.loadUri(it) }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (canGoBack) session.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        session.close()
        super.onDestroy()
    }

    private fun wipe(runtime: GeckoRuntime) {
        runtime.storageController.clearData(StorageController.ClearFlags.ALL)
        session.loadUri(HOME)
        Toast.makeText(this, "Clearing site data", Toast.LENGTH_SHORT).show()
    }

    private fun toUri(input: String): String {
        val t = input.trim()
        return when {
            t.startsWith("http://") || t.startsWith("https://") || t.startsWith("about:") -> t
            t.contains(' ') || !t.contains('.') -> SEARCH + Uri.encode(t)
            else -> "https://$t"
        }
    }

    private companion object {
        const val HOME = "about:blank"
        const val SEARCH = "https://duckduckgo.com/?q="
    }
}
