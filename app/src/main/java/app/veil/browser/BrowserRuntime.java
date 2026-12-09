package app.veil.browser;

import android.content.Context;

import org.mozilla.geckoview.ContentBlocking;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.StorageController;

/** One GeckoRuntime per process, configured from the user's settings. */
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
        runtime = rt;

        applySettings(context);

        if (AppSettings.get(context).wipeOnExit()) {
            rt.getStorageController().clearData(StorageController.ClearFlags.ALL);
        }
        return rt;
    }

    /** Re-applies every setting to the running engine. Safe to call at any time. */
    static synchronized void applySettings(Context context) {
        if (runtime == null) return;
        AppSettings s = AppSettings.get(context);

        runtime.getSettings().setAllowInsecureConnections(
                s.httpsOnly() ? GeckoRuntimeSettings.HTTPS_ONLY : GeckoRuntimeSettings.ALLOW_ALL);
        runtime.getSettings().getContentBlocking().setEnhancedTrackingProtectionLevel(
                s.strictTracking() ? ContentBlocking.EtpLevel.STRICT : ContentBlocking.EtpLevel.DEFAULT);

        HardenedPrefs.apply(context);
    }
}
