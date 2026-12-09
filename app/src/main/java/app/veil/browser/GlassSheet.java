package app.veil.browser;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** A frosted-glass bottom sheet. On phones that allow it, the app behind it blurs. */
final class GlassSheet extends Dialog {
    private final Context ctx;
    private final LinearLayout content;

    GlassSheet(Activity activity, String title) {
        super(activity, R.style.Theme_Veil_Sheet);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        ctx = activity;

        FrameLayout wrapper = new FrameLayout(ctx);
        int m = Glass.dp(ctx, 10);
        wrapper.setPadding(m, m, m, m + Glass.dp(ctx, 8));

        int maxHeight = (int) (ctx.getResources().getDisplayMetrics().heightPixels * 0.78f);
        MaxHeightScrollView scroll = new MaxHeightScrollView(ctx, maxHeight);
        scroll.setBackgroundResource(R.drawable.glass_sheet);
        scroll.setVerticalScrollBarEnabled(false);

        content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        int p = Glass.dp(ctx, 16);
        content.setPadding(p, Glass.dp(ctx, 10), p, p);
        scroll.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrapper.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(wrapper);

        View grabber = new View(ctx);
        grabber.setBackgroundResource(R.drawable.grabber);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(Glass.dp(ctx, 40), Glass.dp(ctx, 4));
        gl.gravity = Gravity.CENTER_HORIZONTAL;
        gl.bottomMargin = Glass.dp(ctx, 10);
        content.addView(grabber, gl);

        if (title != null) {
            TextView t = Glass.text(ctx, title, 22f, true, R.color.glass_text);
            t.setPadding(Glass.dp(ctx, 4), Glass.dp(ctx, 2), 0, Glass.dp(ctx, 6));
            content.addView(t);
        }

        Window w = getWindow();
        if (w != null) {
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setWindowAnimations(android.R.style.Animation_InputMethod);
            enableBlur(activity, w);
        }
    }

    private void enableBlur(Activity activity, Window w) {
        if (Build.VERSION.SDK_INT < 31) return;
        WindowManager wm = activity.getSystemService(WindowManager.class);
        if (wm == null || !wm.isCrossWindowBlurEnabled()) return;
        w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.setBlurBehindRadius(Glass.dp(activity, 22));
        w.setAttributes(lp);
        w.setDimAmount(0.18f);
    }

    void add(View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Glass.dp(ctx, 8);
        content.addView(v, lp);
    }

    void addLabel(String s) {
        content.addView(Glass.label(ctx, s));
    }

    void addRow(int icon, String title, String subtitle, View.OnClickListener click) {
        LinearLayout row = Glass.row(ctx, icon, title, subtitle, null);
        row.setOnClickListener(click);
        add(row);
    }

    private static final class MaxHeightScrollView extends ScrollView {
        private final int max;

        MaxHeightScrollView(Context c, int max) {
            super(c);
            this.max = max;
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST));
        }
    }
}
