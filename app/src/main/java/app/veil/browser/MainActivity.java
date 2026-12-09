package app.veil.browser;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.StorageController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private GeckoRuntime runtime;
    private GeckoSession session;
    private GeckoView geckoView;
    private EditText urlBar;
    private ImageButton backBtn;
    private ImageButton forwardBtn;
    private ImageButton reloadBtn;
    private ProgressBar progressBar;
    private boolean loading;
    private String currentUrl = "";

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        geckoView = findViewById(R.id.gecko);
        urlBar = findViewById(R.id.url);
        progressBar = findViewById(R.id.progress);
        backBtn = findViewById(R.id.btn_back);
        forwardBtn = findViewById(R.id.btn_forward);
        reloadBtn = findViewById(R.id.reload);

        runtime = BrowserRuntime.get(this);
        ExtensionsSheet.attachPrompt(this, runtime);

        // Private mode: nothing persists to disk between runs.
        session = new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(true).build());

        // Workaround from Mozilla's quick-start docs (Bug 1758212).
        session.setContentDelegate(new GeckoSession.ContentDelegate() {});

        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override
            public void onCanGoBack(GeckoSession s, boolean can) {
                setNavEnabled(backBtn, can);
            }

            @Override
            public void onCanGoForward(GeckoSession s, boolean can) {
                setNavEnabled(forwardBtn, can);
            }
        });

        session.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override
            public void onPageStart(GeckoSession s, String url) {
                currentUrl = url;
                loading = true;
                reloadBtn.setImageResource(R.drawable.ic_close);
                if (!urlBar.hasFocus()) {
                    urlBar.setText(isStartPage(url) ? "" : url);
                    urlBar.setSelection(0);
                }
            }

            @Override
            public void onPageStop(GeckoSession s, boolean success) {
                loading = false;
                reloadBtn.setImageResource(R.drawable.ic_reload);
            }

            @Override
            public void onProgressChange(GeckoSession s, int progress) {
                progressBar.setProgress(progress);
                progressBar.setVisibility(progress > 0 && progress < 100 ? View.VISIBLE : View.INVISIBLE);
            }
        });

        session.open(runtime);
        geckoView.setSession(session);

        setNavEnabled(backBtn, false);
        setNavEnabled(forwardBtn, false);

        // Keep the glass bars clear of the status and navigation bars.
        final View topBar = findViewById(R.id.top_bar);
        final View bottomBar = findViewById(R.id.bottom_container);
        final View root = findViewById(R.id.root);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            topBar.setPadding(Glass.dp(this, 12), insets.getSystemWindowInsetTop() + Glass.dp(this, 8),
                    Glass.dp(this, 12), Glass.dp(this, 4));
            bottomBar.setPadding(Glass.dp(this, 12), Glass.dp(this, 8), Glass.dp(this, 12),
                    insets.getSystemWindowInsetBottom() + Glass.dp(this, 8));
            return insets;
        });
        root.requestApplyInsets();

        urlBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                session.loadUri(toUri(v.getText().toString()));
                v.clearFocus();
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                return true;
            }
            return false;
        });

        reloadBtn.setOnClickListener(v -> {
            if (loading) session.stop(); else session.reload();
        });
        backBtn.setOnClickListener(v -> session.goBack(true));
        forwardBtn.setOnClickListener(v -> session.goForward(true));
        findViewById(R.id.btn_home).setOnClickListener(v -> loadStartPage());
        findViewById(R.id.btn_extensions).setOnClickListener(v -> ExtensionsSheet.show(this, runtime));
        findViewById(R.id.btn_menu).setOnClickListener(v -> showMenu());

        if (savedInstanceState == null) {
            Intent intent = getIntent();
            String data = intent != null ? intent.getDataString() : null;
            if (data != null) session.loadUri(data); else loadStartPage();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String data = intent.getDataString();
        if (data != null) session.loadUri(data);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (backBtn.isEnabled()) {
            session.goBack(true);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        ExtensionsSheet.detachPrompt(runtime);
        session.close();
        if (isFinishing() && AppSettings.get(this).wipeOnExit()) {
            runtime.getStorageController().clearData(StorageController.ClearFlags.ALL);
        }
        super.onDestroy();
    }

    // ---- menu ----

    private void showMenu() {
        final GlassSheet s = new GlassSheet(this, null);
        s.addRow(R.drawable.ic_extension, "Extensions", "Add blockers and page tools", v -> {
            s.dismiss();
            ExtensionsSheet.show(this, runtime);
        });
        s.addRow(R.drawable.ic_settings, "Settings", "Search, privacy and DNS", v -> {
            s.dismiss();
            startActivity(new Intent(this, SettingsActivity.class));
        });
        s.addRow(R.drawable.ic_share, "Share page", "Send this link to another app", v -> {
            s.dismiss();
            if (currentUrl.isEmpty() || isStartPage(currentUrl)) {
                Toast.makeText(this, "Open a page first", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, currentUrl);
            startActivity(Intent.createChooser(send, "Share page"));
        });
        s.addRow(R.drawable.ic_delete, "Wipe site data", "Cookies, cache and sessions", v -> {
            s.dismiss();
            wipe();
        });
        s.show();
    }

    private void wipe() {
        runtime.getStorageController().clearData(StorageController.ClearFlags.ALL);
        loadStartPage();
        Toast.makeText(this, "Clearing site data", Toast.LENGTH_SHORT).show();
    }

    // ---- start page and URL handling ----

    private void loadStartPage() {
        AppSettings.Option engine = AppSettings.get(this).engine();
        try (InputStream in = getAssets().open("start.html")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            String html = new String(out.toByteArray(), StandardCharsets.UTF_8)
                    .replace("@@ACTION@@", engine.value)
                    .replace("@@ENGINE@@", engine.label);
            session.loadUri("data:text/html;charset=utf-8;base64,"
                    + Base64.encodeToString(html.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP));
        } catch (IOException e) {
            session.loadUri("about:blank");
        }
    }

    private static boolean isStartPage(String url) {
        return url == null || url.startsWith("data:text/html") || url.equals("about:blank");
    }

    private String toUri(String input) {
        String t = input.trim();
        if (t.startsWith("http://") || t.startsWith("https://") || t.startsWith("about:")) return t;
        if (t.contains(" ") || !t.contains(".")) {
            return AppSettings.get(this).engine().value + "?q=" + Uri.encode(t);
        }
        return "https://" + t;
    }

    private static void setNavEnabled(ImageButton b, boolean enabled) {
        b.setEnabled(enabled);
        b.setAlpha(enabled ? 1f : 0.38f);
    }
}
