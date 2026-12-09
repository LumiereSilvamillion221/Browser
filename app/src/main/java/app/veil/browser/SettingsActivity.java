package app.veil.browser;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.function.Consumer;

public class SettingsActivity extends Activity {
    private AppSettings settings;
    private LinearLayout column;

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settings = AppSettings.get(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(column, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            column.setPadding(Glass.dp(this, 16), insets.getSystemWindowInsetTop() + Glass.dp(this, 12),
                    Glass.dp(this, 16), insets.getSystemWindowInsetBottom() + Glass.dp(this, 28));
            return insets;
        });
        column.setPadding(Glass.dp(this, 16), Glass.dp(this, 40), Glass.dp(this, 16), Glass.dp(this, 28));

        build();
    }

    private void build() {
        column.removeAllViews();

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Glass.iconButton(this, R.drawable.ic_back, 46));
        top.getChildAt(0).setOnClickListener(v -> finish());
        TextView title = Glass.text(this, "Settings", 26f, true, R.color.glass_text);
        title.setPadding(Glass.dp(this, 14), 0, 0, 0);
        top.addView(title);
        column.addView(top);

        column.addView(Glass.label(this, "Search"));
        addRow(Glass.row(this, R.drawable.ic_search, "Search engine", settings.engine().label, chevron()),
                v -> choose("Search engine", AppSettings.ENGINES, settings.engine().id, id -> {
                    settings.setEngine(id);
                    build();
                }));

        column.addView(Glass.label(this, "Privacy"));
        switchRow(R.drawable.ic_shield, "Fingerprint resistance",
                "Makes your browser look generic to trackers. A few sites may look off.",
                settings.fingerprintResistance(), on -> {
                    settings.setFingerprintResistance(on);
                    BrowserRuntime.applySettings(this);
                });
        switchRow(R.drawable.ic_shield, "HTTPS-only mode",
                "Refuses to load pages that aren\u2019t encrypted.",
                settings.httpsOnly(), on -> {
                    settings.setHttpsOnly(on);
                    BrowserRuntime.applySettings(this);
                });
        switchRow(R.drawable.ic_shield, "Strict tracking protection",
                "Blocks trackers, cryptominers and social widgets.",
                settings.strictTracking(), on -> {
                    settings.setStrictTracking(on);
                    BrowserRuntime.applySettings(this);
                });
        switchRow(R.drawable.ic_delete, "Clear data when Veil closes",
                "Wipes cookies, cache and site data every time.",
                settings.wipeOnExit(), settings::setWipeOnExit);

        column.addView(Glass.label(this, "Network"));
        addRow(Glass.row(this, R.drawable.ic_shield, "Encrypted DNS", settings.dns().label, chevron()),
                v -> choose("Encrypted DNS", AppSettings.DNS, settings.dns().id, id -> {
                    settings.setDns(id);
                    BrowserRuntime.applySettings(this);
                    build();
                }));

        column.addView(Glass.label(this, "About"));
        addRow(Glass.row(this, R.drawable.ic_home, "Veil " + versionName(),
                "Always-private browsing on Gecko, the Firefox engine.", null), null);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private View chevron() {
        ImageView v = new ImageView(this);
        v.setImageResource(R.drawable.ic_chevron);
        v.setLayoutParams(new LinearLayout.LayoutParams(Glass.dp(this, 22), Glass.dp(this, 22)));
        return v;
    }

    private void addRow(View row, View.OnClickListener click) {
        if (click != null) row.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Glass.dp(this, 8);
        column.addView(row, lp);
    }

    private void switchRow(int icon, String title, String subtitle, boolean checked, Consumer<Boolean> onChange) {
        final Switch sw = new Switch(this);
        sw.setChecked(checked);
        LinearLayout row = Glass.row(this, icon, title, subtitle, sw);
        sw.setOnCheckedChangeListener((b, on) -> onChange.accept(on));
        addRow(row, v -> sw.toggle());
    }

    private void choose(String title, AppSettings.Option[] options, String currentId, Consumer<String> onPick) {
        final GlassSheet sheet = new GlassSheet(this, title);
        for (final AppSettings.Option o : options) {
            View trailing = null;
            if (o.id.equals(currentId)) {
                ImageView check = new ImageView(this);
                check.setImageResource(R.drawable.ic_check);
                check.setLayoutParams(new LinearLayout.LayoutParams(Glass.dp(this, 24), Glass.dp(this, 24)));
                trailing = check;
            }
            LinearLayout row = Glass.row(this, 0, o.label, null, trailing);
            row.setOnClickListener(v -> {
                onPick.accept(o.id);
                sheet.dismiss();
            });
            sheet.add(row);
        }
        sheet.show();
    }
}
