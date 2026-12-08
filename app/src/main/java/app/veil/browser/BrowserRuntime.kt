package app.veil.browser

import android.content.Context
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

/** One GeckoRuntime per process, configured with privacy-first defaults. */
object BrowserRuntime {
    private var runtime: GeckoRuntime? = null

    @Synchronized
    fun get(context: Context): GeckoRuntime {
        runtime?.let { return it }

        val settings = GeckoRuntimeSettings.Builder()
            .aboutConfigEnabled(true) // lets you verify prefs yourself at about:config
            .remoteDebuggingEnabled(false)
            .consoleOutput(false)
            .build()

        val rt = GeckoRuntime.create(context.applicationContext, settings)

        rt.settings.setAllowInsecureConnections(GeckoRuntimeSettings.HTTPS_ONLY)
        rt.settings.contentBlocking.setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)

        HardenedPrefs.apply(rt)

        runtime = rt
        return rt
    }
}
