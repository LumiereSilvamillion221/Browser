package app.veil.browser;

import android.util.Log;

import org.mozilla.geckoview.GeckoPreferenceController;
import org.mozilla.geckoview.GeckoRuntime;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Starting set of Firefox prefs, in the spirit of LibreWolf / Mullvad Browser.
 * Open about:config in the app to check which ones actually took effect.
 * Expect some site breakage from resistFingerprinting; remove prefs to taste.
 */
final class HardenedPrefs {
    private static final String TAG = "VeilPrefs";
    private static final Map<String, Object> PREFS = new LinkedHashMap<>();

    static {
        PREFS.put("privacy.resistFingerprinting", true);
        PREFS.put("privacy.fingerprintingProtection", true);
        PREFS.put("privacy.trackingprotection.enabled", true);
        PREFS.put("privacy.trackingprotection.fingerprinting.enabled", true);
        PREFS.put("privacy.trackingprotection.cryptomining.enabled", true);
        PREFS.put("privacy.trackingprotection.socialtracking.enabled", true);
        PREFS.put("dom.security.https_only_mode", true);
        PREFS.put("geo.enabled", false);
        PREFS.put("media.peerconnection.ice.default_address_only", true); // limit WebRTC local-IP leaks

        PREFS.put("network.cookie.cookieBehavior", 5);               // total cookie protection
        PREFS.put("network.http.referer.XOriginTrimmingPolicy", 2);  // cross-origin referrers: origin only
        PREFS.put("network.trr.mode", 3);                            // DNS-over-HTTPS only, no fallback

        PREFS.put("network.trr.uri", "https://dns.mullvad.net/dns-query");
        PREFS.put("network.trr.bootstrapAddr", "194.242.2.2");       // so the DoH host itself resolves
    }

    private HardenedPrefs() {}

    static void apply(GeckoRuntime runtime) {
        GeckoPreferenceController ctl = runtime.getPreferenceController();
        int branch = GeckoPreferenceController.PREF_BRANCH_USER;
        for (Map.Entry<String, Object> e : PREFS.entrySet()) {
            String name = e.getKey();
            Object v = e.getValue();
            try {
                if (v instanceof Boolean) {
                    ctl.setGeckoPref(name, (Boolean) v, branch);
                } else if (v instanceof Integer) {
                    ctl.setGeckoPref(name, (Integer) v, branch);
                } else {
                    ctl.setGeckoPref(name, (String) v, branch);
                }
            } catch (Throwable t) {
                Log.w(TAG, "Could not set " + name, t);
            }
        }
    }
}
