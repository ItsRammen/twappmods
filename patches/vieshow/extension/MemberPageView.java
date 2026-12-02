package vieshow.english.extension;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.window.OnBackInvokedCallback;

abstract class MemberPageView extends LinearLayout {
    static final String PAGE_TAG = "vieshow.member.page";
    static final int TEXT = 0xff171717;
    static final int SECONDARY = 0xff666666;
    static final int DIVIDER = 0xffededed;
    static final int ACCENT = 0xff4d5485;

    final Activity activity;
    private View previousPage;
    private int previousAccessibility;
    private FrameLayout host;
    private Runnable unregisterBack;

    MemberPageView(Activity activity, String pageTitle, String backLabel) {
        super(activity);
        this.activity = activity;
        setTag(PAGE_TAG);
        setOrientation(VERTICAL);
        setBackgroundColor(Color.WHITE);
        setClickable(true);
        setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 28) setAccessibilityPaneTitle(pageTitle);
        setOnApplyWindowInsetsListener((page, insets) -> {
            applyInsets(insets);
            return insets;
        });

        FrameLayout header = new FrameLayout(activity);
        TextView title = text(pageTitle, 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams titleSize = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        titleSize.setMargins(dp(56), dp(8), dp(56), dp(8));
        header.addView(title, titleSize);

        View back = new BackArrow(activity);
        back.setContentDescription(backLabel);
        back.setBackground(ripple(Color.WHITE, 28));
        back.setOnClickListener(view -> close());
        header.addView(back, new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.START | Gravity.CENTER_VERTICAL));
        addView(header, new LayoutParams(-1, dp(56)));
        divider(this);

    }

    void open(FrameLayout container) {
        host = container;
        previousPage = host.getChildAt(0);
        if (previousPage != null) {
            previousAccessibility = previousPage.getImportantForAccessibility();
            previousPage.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        host.addView(this, new FrameLayout.LayoutParams(-1, -1));
        requestFocus();
        requestApplyInsets();
        if (Build.VERSION.SDK_INT >= 33) {
            unregisterBack = BackCallback.register(activity, this::close);
        }
    }

    void close() {
        if (host != null && getParent() == host) {
            host.removeView(this);
        } else {
            restorePreviousPage();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (unregisterBack != null) {
            unregisterBack.run();
            unregisterBack = null;
        }
        restorePreviousPage();
        super.onDetachedFromWindow();
    }

    private void restorePreviousPage() {
        if (previousPage != null) {
            previousPage.setImportantForAccessibility(previousAccessibility);
            previousPage = null;
        }
        host = null;
    }

    @SuppressWarnings("deprecation")
    private void applyInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets bars = insets.getInsets(
                WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            setPadding(bars.left, bars.top, bars.right, bars.bottom);
        } else {
            setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
        }
    }

    final void divider(LinearLayout parent) {
        View line = new View(activity);
        line.setBackgroundColor(DIVIDER);
        parent.addView(line, new LayoutParams(-1, dp(1)));
    }

    final TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    final RippleDrawable ripple(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(0x26000000), background, null);
    }

    final int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class BackCallback {
        static Runnable register(Activity activity, Runnable action) {
            android.window.OnBackInvokedDispatcher dispatcher = activity.getOnBackInvokedDispatcher();
            OnBackInvokedCallback callback = action::run;
            dispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback);
            return () -> dispatcher.unregisterOnBackInvokedCallback(callback);
        }
    }

    private final class BackArrow extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        BackArrow(Activity context) {
            super(context);
            paint.setColor(TEXT);
            paint.setStrokeWidth(dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float x = getWidth() / 2f;
            float y = getHeight() / 2f;
            canvas.drawLine(x - dp(7), y, x + dp(7), y, paint);
            canvas.drawLine(x - dp(7), y, x, y - dp(7), paint);
            canvas.drawLine(x - dp(7), y, x, y + dp(7), paint);
        }
    }
}
