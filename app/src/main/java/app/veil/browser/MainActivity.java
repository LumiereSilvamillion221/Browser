package app.veil.browser;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.StorageController;

public class MainActivity extends Activity {
    private static final String HOME = "about:blank";
    private static final String SEARCH = "https://duckduckgo.com/?q=";

    private GeckoView geckoView;
    private EditText urlBar;
    private ProgressBar progressBar;
    private GeckoSession session;
    private boolean canGoBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        geckoView = findViewById(R.id.gecko);
        urlBar = findViewById(R.id.url);
        progressBar = findViewById(R.id.progress);

        final GeckoRuntime runtime = BrowserRuntime.get(this);

        // Private mode: nothing persists to disk between runs.
        session = new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(true).build());

        // Workaround from Mozilla's quick-start docs (Bug 1758212).
        session.setContentDelegate(new GeckoSession.ContentDelegate() {});

        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override
            public void onCanGoBack(GeckoSession s, boolean can) {
                canGoBack = can;
            }
        });

        session.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override
            public void onPageStart(GeckoSession s, String url) {
                if (!urlBar.hasFocus()) urlBar.setText(url);
            }

            @Override
            public void onProgressChange(GeckoSession s, int progress) {
                progressBar.setProgress(progress);
                progressBar.setVisibility(progress > 0 && progress < 100 ? View.VISIBLE : View.GONE);
            }
        });

        session.open(runtime);
        geckoView.setSession(session);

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

        findViewById(R.id.wipe).setOnClickListener(v -> wipe(runtime));

        if (savedInstanceState == null) {
            Intent intent = getIntent();
            String data = intent != null ? intent.getDataString() : null;
            session.loadUri(data != null ? data : HOME);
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
        if (canGoBack) {
            session.goBack(true);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        session.close();
        super.onDestroy();
    }

    private void wipe(GeckoRuntime runtime) {
        runtime.getStorageController().clearData(StorageController.ClearFlags.ALL);
        session.loadUri(HOME);
        Toast.makeText(this, "Clearing site data", Toast.LENGTH_SHORT).show();
    }

    private static String toUri(String input) {
        String t = input.trim();
        if (t.startsWith("http://") || t.startsWith("https://") || t.startsWith("about:")) return t;
        if (t.contains(" ") || !t.contains(".")) return SEARCH + Uri.encode(t);
        return "https://" + t;
    }
}
