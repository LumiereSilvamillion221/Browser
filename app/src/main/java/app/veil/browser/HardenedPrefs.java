package app.veil.browser;

import android.content.Context;
import android.util.Log;

import org.mozilla.geckoview.GeckoPreferenceController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Firefox prefs in the spirit of LibreWolf / Mullvad Browser, driven by the Settings screen.
 * Open about:config in the app to check which ones actually took effect.
 */
final class HardenedPrefs {
    private static final String TAG = "VeilPrefs";

    private HardenedPrefs() {}

    /** Call after GeckoRuntime.create(), and again whenever a setting changes. */
    static void apply(Context context) {
        AppSettings s = AppSettings.get(context);
        Map<String, Object> prefs = new LinkedHashMap<>();

        prefs.put("privacy.resistFingerprinting", s.fingerprintResistance());
        prefs.put("privacy.fingerprintingProtection", true);
        prefs.put("privacy.trackingprotection.enabled", true);
        prefs.put("privacy.trackingprotection.fingerprinting.enabled", true);
        prefs.put("privacy.trackingprotection.cryptomining.enabled", true);
        prefs.put("privacy.trackingprotection.socialtracking.enabled", true);
        prefs.put("dom.security.https_only_mode", s.httpsOnly());
        prefs.put("geo.enabled", false);
        prefs.put("media.peerconnection.ice.default_address_only", true); // limit WebRTC local-IP leaks

        prefs.put("network.cookie.cookieBehavior", 5);               // total cookie protection
        prefs.put("network.http.referer.XOriginTrimmingPolicy", 2);  // cross-origin referrers: origin only

        AppSettings.Option dns = s.dns();
        prefs.put("network.trr.mode", dns.value.isEmpty() ? 0 : 3);  // 3 = DoH only, no fallback
        prefs.put("network.trr.uri", dns.value);
        prefs.put("network.trr.bootstrapAddr", dns.extra);

        int branch = GeckoPreferenceController.PREF_BRANCH_USER;
        for (Map.Entry<String, Object> e : prefs.entrySet()) {
            String name = e.getKey();
            Object v = e.getValue();
            try {
                if (v instanceof Boolean) {
                    GeckoPreferenceController.setGeckoPref(name, (Boolean) v, branch);
                } else if (v instanceof Integer) {
                    GeckoPreferenceController.setGeckoPref(name, (Integer) v, branch);
                } else {
                    GeckoPreferenceController.setGeckoPref(name, (String) v, branch);
                }
            } catch (Throwable t) {
                Log.w(TAG, "Could not set " + name, t);
            }
        }
    }
}
