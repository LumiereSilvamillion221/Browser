package app.veil.browser;

import android.content.Context;

import org.mozilla.geckoview.ContentBlocking;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;

/** One GeckoRuntime per process, configured with privacy-first defaults. */
final class BrowserRuntime {
    private static GeckoRuntime runtime;

    private BrowserRuntime() {}

    static synchronized GeckoRuntime get(Context context) {
        if (runtime != null) return runtime;

        GeckoRuntimeSettings settings = new GeckoRuntimeSettings.Builder()
                .aboutConfigEnabled(true) // lets you verify prefs yourself at about:config
                .remoteDebuggingEnabled(false)
                .consoleOutput(false)
                .build();

        GeckoRuntime rt = GeckoRuntime.create(context.getApplicationContext(), settings);

        rt.getSettings().setAllowInsecureConnections(GeckoRuntimeSettings.HTTPS_ONLY);
        rt.getSettings().getContentBlocking()
                .setEnhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT);

        HardenedPrefs.apply(rt);

        runtime = rt;
        return rt;
    }
}
