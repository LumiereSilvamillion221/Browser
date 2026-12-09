package app.veil.browser;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** Small helpers for building liquid-glass UI in code. */
final class Glass {
    private Glass() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, CharSequence s, float sp, boolean bold, int colorRes) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(c.getColor(colorRes));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static TextView label(Context c, CharSequence s) {
        TextView t = text(c, s.toString().toUpperCase(Locale.ROOT), 12f, true, R.color.glass_text_dim);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(c, 8), dp(c, 18), 0, dp(c, 2));
        return t;
    }

    /** A glass row: optional round icon, title, optional subtitle, optional trailing view. */
    static LinearLayout row(Context c, int iconRes, CharSequence title, CharSequence subtitle, View trailing) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.btn_glass_row);
        int p = dp(c, 12);
        row.setPadding(p, p, p, p);

        if (iconRes != 0) {
            ImageView icon = new ImageView(c);
            icon.setImageResource(iconRes);
            icon.setBackgroundResource(R.drawable.glass_circle);
            int ip = dp(c, 11);
            icon.setPadding(ip, ip, ip, ip);
            row.addView(icon, new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)));
        }

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(c, title, 16f, true, R.color.glass_text));
        if (subtitle != null) {
            TextView sub = text(c, subtitle, 13f, false, R.color.glass_text_dim);
            sub.setPadding(0, dp(c, 2), 0, 0);
            texts.addView(sub);
        }
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tl.setMarginStart(iconRes != 0 ? dp(c, 12) : dp(c, 4));
        tl.setMarginEnd(dp(c, 8));
        row.addView(texts, tl);

        if (trailing != null) row.addView(trailing);
        return row;
    }

    static ImageButton iconButton(Context c, int iconRes, int sizeDp) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(iconRes);
        b.setBackgroundResource(R.drawable.btn_glass_circle);
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int p = dp(c, sizeDp * 0.25f);
        b.setPadding(p, p, p, p);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return b;
    }

    static TextView button(Context c, CharSequence label, boolean accent) {
        TextView t = text(c, label, 14f, true, accent ? android.R.color.white : R.color.glass_text);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundResource(accent ? R.drawable.btn_glass_accent : R.drawable.btn_glass_row);
        t.setPadding(dp(c, 18), dp(c, 11), dp(c, 18), dp(c, 11));
        t.setClickable(true);
        return t;
    }
}
