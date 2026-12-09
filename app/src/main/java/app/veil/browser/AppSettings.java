package app.veil.browser;

import android.content.Context;
import android.content.SharedPreferences;

/** User-facing settings, stored privately on the device. */
final class AppSettings {

    static final class Option {
        final String id;
        final String label;
        final String value;
        final String extra;

        Option(String id, String label, String value, String extra) {
            this.id = id;
            this.label = label;
            this.value = value;
            this.extra = extra;
        }
    }

    /** value = search page URL (the query goes in ?q=) */
    static final Option[] ENGINES = {
        new Option("ddg", "DuckDuckGo", "https://duckduckgo.com/", ""),
        new Option("brave", "Brave Search", "https://search.brave.com/search", ""),
        new Option("startpage", "Startpage", "https://www.startpage.com/do/search", ""),
        new Option("mojeek", "Mojeek", "https://www.mojeek.com/search", ""),
    };

    /** value = DNS-over-HTTPS URL, extra = bootstrap IP so the DoH host itself can be resolved */
    static final Option[] DNS = {
        new Option("mullvad", "Mullvad", "https://dns.mullvad.net/dns-query", "194.242.2.2"),
        new Option("cloudflare", "Cloudflare", "https://mozilla.cloudflare-dns.com/dns-query", "1.1.1.1"),
        new Option("quad9", "Quad9", "https://dns.quad9.net/dns-query", "9.9.9.9"),
        new Option("off", "Off (use system DNS)", "", ""),
    };

    private static AppSettings instance;
    private final SharedPreferences sp;

    private AppSettings(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("veil_settings", Context.MODE_PRIVATE);
    }

    static synchronized AppSettings get(Context c) {
        if (instance == null) instance = new AppSettings(c);
        return instance;
    }

    Option engine() { return find(ENGINES, sp.getString("engine", "ddg")); }
    void setEngine(String id) { sp.edit().putString("engine", id).apply(); }

    Option dns() { return find(DNS, sp.getString("dns", "mullvad")); }
    void setDns(String id) { sp.edit().putString("dns", id).apply(); }

    boolean fingerprintResistance() { return sp.getBoolean("rfp", true); }
    void setFingerprintResistance(boolean v) { sp.edit().putBoolean("rfp", v).apply(); }

    boolean httpsOnly() { return sp.getBoolean("https_only", true); }
    void setHttpsOnly(boolean v) { sp.edit().putBoolean("https_only", v).apply(); }

    boolean strictTracking() { return sp.getBoolean("strict_tracking", true); }
    void setStrictTracking(boolean v) { sp.edit().putBoolean("strict_tracking", v).apply(); }

    boolean wipeOnExit() { return sp.getBoolean("wipe_on_exit", false); }
    void setWipeOnExit(boolean v) { sp.edit().putBoolean("wipe_on_exit", v).apply(); }

    private static Option find(Option[] all, String id) {
        for (Option o : all) {
            if (o.id.equals(id)) return o;
        }
        return all[0];
    }
}
