package app.veil.browser

import android.util.Log
import org.mozilla.geckoview.GeckoPreferenceController
import org.mozilla.geckoview.GeckoRuntime

/**
 * Starting set of Firefox prefs, in the spirit of LibreWolf / Mullvad Browser.
 * Open about:config in the app to check which ones actually took effect.
 * Expect some site breakage from resistFingerprinting; remove prefs to taste.
 */
object HardenedPrefs {
    private const val TAG = "VeilPrefs"

    private val booleans = mapOf(
        "privacy.resistFingerprinting" to true,
        "privacy.fingerprintingProtection" to true,
        "privacy.trackingprotection.enabled" to true,
        "privacy.trackingprotection.fingerprinting.enabled" to true,
        "privacy.trackingprotection.cryptomining.enabled" to true,
        "privacy.trackingprotection.socialtracking.enabled" to true,
        "dom.security.https_only_mode" to true,
        "geo.enabled" to false,
        "media.peerconnection.ice.default_address_only" to true, // limit WebRTC local-IP leaks
    )

    private val ints = mapOf(
        "network.cookie.cookieBehavior" to 5,          // total cookie protection
        "network.http.referer.XOriginTrimmingPolicy" to 2, // cross-origin referrers: origin only
        "network.trr.mode" to 3,                       // DNS-over-HTTPS only, no fallback
    )

    private val strings = mapOf(
        "network.trr.uri" to "https://dns.mullvad.net/dns-query",
        "network.trr.bootstrapAddr" to "194.242.2.2",  // so the DoH host itself can be resolved
    )

    fun apply(runtime: GeckoRuntime) {
        val ctl = runtime.preferenceController
        val branch = GeckoPreferenceController.PREF_BRANCH_USER
        booleans.forEach { (k, v) -> attempt(k) { ctl.setGeckoPref(k, v, branch) } }
        ints.forEach { (k, v) -> attempt(k) { ctl.setGeckoPref(k, v, branch) } }
        strings.forEach { (k, v) -> attempt(k) { ctl.setGeckoPref(k, v, branch) } }
    }

    private fun attempt(name: String, block: () -> Unit) {
        runCatching(block).onFailure { Log.w(TAG, "Could not set $name", it) }
    }
}
