package app.veil.browser;

import android.app.Activity;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.WebExtension;
import org.mozilla.geckoview.WebExtensionController;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lists, installs, toggles and removes Firefox extensions (from addons.mozilla.org). */
final class ExtensionsSheet {

    private static final String[][] RECOMMENDED = {
        {"uBlock Origin", "ublock-origin", "Fast, efficient ad and tracker blocker"},
        {"Privacy Badger", "privacy-badger17", "Learns and blocks invisible trackers"},
        {"ClearURLs", "clearurls", "Strips tracking junk from links"},
        {"Decentraleyes", "decentraleyes", "Loads common libraries locally, not from CDNs"},
        {"Dark Reader", "darkreader", "Dark mode for every website"},
    };

    private final Activity activity;
    private final WebExtensionController controller;
    private final GlassSheet sheet;
    private final LinearLayout installedBox;
    private final LinearLayout recommendedBox;
    private List<WebExtension> installed = new ArrayList<>();

    static void show(Activity activity, GeckoRuntime runtime) {
        new ExtensionsSheet(activity, runtime).sheet.show();
    }

    // ---- permission prompt shown when an extension is being installed ----

    static void attachPrompt(final Activity activity, GeckoRuntime runtime) {
        runtime.getWebExtensionController().setPromptDelegate(new WebExtensionController.PromptDelegate() {
            @Override
            public GeckoResult<WebExtension.PermissionPromptResponse> onInstallPromptRequest(
                    final WebExtension extension, final String[] permissions, final String[] origins,
                    final String[] dataCollectionPermissions) {
                final GeckoResult<WebExtension.PermissionPromptResponse> result = new GeckoResult<>();
                activity.runOnUiThread(() ->
                        showPrompt(activity, extension, permissions, origins, dataCollectionPermissions, result));
                return result;
            }
        });
    }

    static void detachPrompt(GeckoRuntime runtime) {
        runtime.getWebExtensionController().setPromptDelegate(null);
    }

    private static void showPrompt(Activity a, WebExtension ext, String[] permissions, String[] origins,
                                   String[] dataCollection,
                                   final GeckoResult<WebExtension.PermissionPromptResponse> result) {
        final boolean[] done = {false};
        final GlassSheet s = new GlassSheet(a, "Add " + nameOf(ext) + "?");

        s.add(Glass.text(a, "This extension will be able to:", 14f, false, R.color.glass_text_dim));
        for (String line : describe(permissions, origins)) {
            TextView t = Glass.text(a, "\u2022  " + line, 15f, false, R.color.glass_text);
            t.setPadding(Glass.dp(a, 6), Glass.dp(a, 2), 0, Glass.dp(a, 2));
            s.add(t);
        }
        if (dataCollection != null && dataCollection.length > 0) {
            s.add(Glass.text(a, "It also asks to collect: " + String.join(", ", dataCollection),
                    13f, false, R.color.glass_text_dim));
        }
        s.add(Glass.text(a, "Everything in Veil is private browsing, so it will run there.",
                13f, false, R.color.glass_text_dim));

        LinearLayout buttons = new LinearLayout(a);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancel = Glass.button(a, "Cancel", false);
        TextView add = Glass.button(a, "Add extension", true);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f);
        l1.setMarginEnd(Glass.dp(a, 10));
        buttons.addView(cancel, l1);
        buttons.addView(add, l2);
        s.add(buttons);

        cancel.setOnClickListener(v -> s.dismiss());
        add.setOnClickListener(v -> {
            done[0] = true;
            result.complete(new WebExtension.PermissionPromptResponse(true, true, false));
            s.dismiss();
        });
        s.setOnDismissListener(d -> {
            if (!done[0]) {
                done[0] = true;
                result.complete(new WebExtension.PermissionPromptResponse(false, false, false));
            }
        });
        s.show();
    }

    private static List<String> describe(String[] permissions, String[] origins) {
        List<String> out = new ArrayList<>();
        boolean allSites = false;
        int sites = 0;
        for (String o : origins) {
            if (o.equals("<all_urls>") || o.equals("*://*/*") || o.equals("https://*/*") || o.equals("http://*/*")) {
                allSites = true;
            } else {
                sites++;
            }
        }
        if (allSites) {
            out.add("Read and change your data on all websites");
        } else if (sites > 0) {
            out.add("Read and change your data on " + sites + (sites == 1 ? " site" : " sites"));
        }
        for (String p : permissions) {
            String f = friendly(p);
            if (f != null) out.add(f);
        }
        if (out.isEmpty()) out.add("Run without any special permissions");
        return out;
    }

    private static String friendly(String p) {
        switch (p) {
            case "storage":
            case "unlimitedStorage":
            case "alarms":
            case "menus":
            case "contextMenus":
            case "idle":
            case "theme":
                return null; // harmless housekeeping
            case "webRequest":
                return "Watch network requests";
            case "webRequestBlocking":
            case "declarativeNetRequest":
            case "declarativeNetRequestWithHostAccess":
            case "declarativeNetRequestFeedback":
                return "Block or change network requests";
            case "tabs":
                return "See your open tabs";
            case "activeTab":
                return "Use the current tab when you tap it";
            case "scripting":
                return "Run scripts on pages";
            case "cookies":
                return "Read and change cookies";
            case "privacy":
                return "Change privacy settings";
            case "dns":
                return "Look up domain names";
            case "downloads":
                return "Manage downloads";
            case "history":
                return "Read your browsing history";
            case "bookmarks":
                return "Read and change bookmarks";
            case "clipboardWrite":
                return "Copy to your clipboard";
            case "notifications":
                return "Show notifications";
            case "webNavigation":
                return "See page navigation";
            default:
                return "Permission: " + p;
        }
    }

    // ---- the sheet itself ----

    private ExtensionsSheet(final Activity a, GeckoRuntime runtime) {
        activity = a;
        controller = runtime.getWebExtensionController();
        sheet = new GlassSheet(a, "Extensions");

        sheet.addLabel("Installed");
        installedBox = vertical(a);
        sheet.add(installedBox);

        sheet.addLabel("Recommended");
        recommendedBox = vertical(a);
        sheet.add(recommendedBox);

        sheet.addLabel("Add from a link");
        LinearLayout inputRow = new LinearLayout(a);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText input = new EditText(a);
        input.setHint("addons.mozilla.org link or .xpi URL");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setSingleLine(true);
        input.setTextSize(14f);
        input.setTextColor(a.getColor(R.color.glass_text));
        input.setHintTextColor(a.getColor(R.color.glass_text_dim));
        input.setBackgroundResource(R.drawable.bg_input);
        input.setPadding(Glass.dp(a, 16), Glass.dp(a, 12), Glass.dp(a, 16), Glass.dp(a, 12));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        il.setMarginEnd(Glass.dp(a, 10));
        inputRow.addView(input, il);
        TextView go = Glass.button(a, "Install", true);
        inputRow.addView(go);
        sheet.add(inputRow);
        go.setOnClickListener(v -> {
            String uri = toInstallUri(input.getText().toString());
            if (uri == null) {
                toast("Enter an addons.mozilla.org link or a .xpi URL");
            } else {
                install(uri);
            }
        });

        sheet.add(Glass.text(a, "Extensions must come from addons.mozilla.org. Toolbar buttons and popups "
                + "aren\u2019t supported yet, but blockers and page tools work.",
                12f, false, R.color.glass_text_dim));

        render();
        refresh();
    }

    private static LinearLayout vertical(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void addGap(LinearLayout box, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Glass.dp(activity, 8);
        box.addView(v, lp);
    }

    private void render() {
        installedBox.removeAllViews();
        if (installed.isEmpty()) {
            TextView t = Glass.text(activity, "Nothing installed yet. Pick one below.", 14f, false,
                    R.color.glass_text_dim);
            t.setPadding(Glass.dp(activity, 8), Glass.dp(activity, 4), 0, Glass.dp(activity, 4));
            installedBox.addView(t);
        }
        for (final WebExtension e : installed) {
            String version = e.metaData != null && e.metaData.version != null ? "v" + e.metaData.version : null;
            boolean enabled = e.metaData == null || e.metaData.enabled;

            LinearLayout trailing = new LinearLayout(activity);
            trailing.setOrientation(LinearLayout.HORIZONTAL);
            trailing.setGravity(Gravity.CENTER_VERTICAL);
            final Switch sw = new Switch(activity);
            sw.setChecked(enabled);
            trailing.addView(sw);
            ImageButton del = Glass.iconButton(activity, R.drawable.ic_delete, 40);
            ((LinearLayout.LayoutParams) del.getLayoutParams()).setMarginStart(Glass.dp(activity, 8));
            trailing.addView(del);

            sw.setOnCheckedChangeListener((b, on) -> {
                if (!b.isPressed()) return;
                GeckoResult<WebExtension> r = on
                        ? controller.enable(e, WebExtensionController.EnableSource.USER)
                        : controller.disable(e, WebExtensionController.EnableSource.USER);
                r.accept(x -> refresh(), err -> toast("Couldn\u2019t change that extension"));
            });
            del.setOnClickListener(v -> controller.uninstall(e).accept(
                    x -> {
                        toast("Removed " + nameOf(e));
                        refresh();
                    },
                    err -> toast("Couldn\u2019t remove it")));

            addGap(installedBox, Glass.row(activity, R.drawable.ic_extension, nameOf(e), version, trailing));
        }

        recommendedBox.removeAllViews();
        for (final String[] r : RECOMMENDED) {
            boolean has = isInstalled(r[0]);
            View action;
            if (has) {
                action = Glass.text(activity, "Added", 13f, true, R.color.glass_text_dim);
            } else {
                action = Glass.button(activity, "Add", true);
                action.setOnClickListener(v -> install(amoUrl(r[1])));
            }
            addGap(recommendedBox, Glass.row(activity, R.drawable.ic_extension, r[0], r[2], action));
        }
    }

    private boolean isInstalled(String name) {
        for (WebExtension e : installed) {
            if (nameOf(e).equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private void refresh() {
        controller.list().accept(
                list -> {
                    installed = list == null ? new ArrayList<WebExtension>() : list;
                    render();
                },
                err -> toast("Couldn\u2019t load your extensions"));
    }

    private void install(String uri) {
        toast("Downloading\u2026");
        controller.install(uri).accept(
                ext -> {
                    toast("Added " + nameOf(ext));
                    controller.setAllowedInPrivateBrowsing(ext, true).accept(x -> refresh(), err -> refresh());
                },
                err -> toast("Not installed (cancelled or failed)"));
    }

    private void toast(String s) {
        Toast.makeText(activity, s, Toast.LENGTH_SHORT).show();
    }

    private static String nameOf(WebExtension e) {
        if (e.metaData != null && e.metaData.name != null && !e.metaData.name.isEmpty()) {
            return e.metaData.name;
        }
        return e.id;
    }

    private static String amoUrl(String slug) {
        return "https://addons.mozilla.org/firefox/downloads/latest/" + slug + "/latest.xpi";
    }

    /** Accepts an AMO page link, a bare add-on name like "ublock-origin", or a direct https .xpi URL. */
    static String toInstallUri(String raw) {
        String s = raw.trim();
        if (s.isEmpty()) return null;
        if (!s.contains("/") && !s.contains(" ") && !s.contains(".")) {
            return amoUrl(s.toLowerCase(Locale.ROOT));
        }
        if (s.startsWith("addons.mozilla.org")) s = "https://" + s;
        if (!s.startsWith("https://")) return null;

        int i = s.indexOf("/addon/");
        if (s.contains("addons.mozilla.org") && i >= 0) {
            String rest = s.substring(i + 7);
            int end = 0;
            while (end < rest.length() && "/?#".indexOf(rest.charAt(end)) < 0) end++;
            String slug = rest.substring(0, end);
            if (!slug.isEmpty()) return amoUrl(slug);
        }
        String path = s;
        int q = path.indexOf('?');
        if (q >= 0) path = path.substring(0, q);
        return path.endsWith(".xpi") ? s : null;
    }
}
