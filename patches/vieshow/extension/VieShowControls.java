package vieshow.english.extension;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListPopupWindow;
import android.widget.RadioButton;
import android.widget.TextView;

import java.util.List;
import java.util.function.Consumer;

final class VieShowControls {
    private static final int INK = 0xff171717;
    private static final int BLUE = 0xff275b9d;
    private static final int OUTLINE = 0xffbdbdbd;
    private static final int PILL = 0xffededed;
    private static final int DISABLED = 0xffe3e3e3;
    private static final int DISABLED_TEXT = 0xff777777;

    private VieShowControls() {}

    static Button pill(Context context, String label) {
        Button button = new Button(context);
        configure(button, label, 14);
        stylePill(button);
        return button;
    }

    static void stylePill(TextView choice) {
        Context context = choice.getContext();
        StateListDrawable background = new StateListDrawable();
        for (int state : new int[] {android.R.attr.state_checked, android.R.attr.state_selected}) {
            background.addState(new int[] {state}, ripple(context, INK, 100, 0, true));
        }
        background.addState(new int[0], ripple(context, PILL, 100, 0, false));
        choice.setBackground(background);
        choice.setTextColor(new ColorStateList(
            new int[][] {{android.R.attr.state_checked}, {android.R.attr.state_selected}, {}},
            new int[] {Color.WHITE, Color.WHITE, INK}));
    }

    static RadioButton languagePill(Context context, String label) {
        RadioButton option = new RadioButton(context);
        configure(option, label, 15);
        option.setButtonDrawable((Drawable) null);
        stylePill(option);
        return option;
    }

    static Button action(Context context, String label) {
        Button button = new Button(context);
        styleAction(button, label, true);
        return button;
    }

    static void styleAction(Button button, String label, boolean primary) {
        configure(button, label, 16);
        Context context = button.getContext();
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[] {-android.R.attr.state_enabled}, shape(context, DISABLED, 10, 0));
        background.addState(new int[0], ripple(context, primary ? BLUE : Color.WHITE, 10,
            primary ? 0 : OUTLINE, primary));
        button.setBackground(background);
        button.setTextColor(new ColorStateList(
            new int[][] {{-android.R.attr.state_enabled}, {}},
            new int[] {DISABLED_TEXT, primary ? Color.WHITE : INK}));
    }

    static Button dropdown(Context context, List<String> items, String current, Consumer<String> select) {
        Button anchor = new Button(context);
        configure(anchor, current, 16);
        anchor.setBackground(ripple(context, Color.WHITE, 10, OUTLINE, false));
        anchor.setTextColor(INK);
        anchor.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        anchor.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        anchor.setCompoundDrawablePadding(dp(context, 8));
        anchor.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, new Chevron(context), null);

        ListPopupWindow popup = new ListPopupWindow(context);
        popup.setAnchorView(anchor);
        popup.setModal(true);
        popup.setBackgroundDrawable(shape(context, Color.WHITE, 10, OUTLINE));
        popup.setVerticalOffset(dp(context, 4));
        popup.setAdapter(new ArrayAdapter<String>(context, android.R.layout.simple_list_item_1, items) {
            @Override
            public View getView(int position, View recycled, ViewGroup parent) {
                TextView item = (TextView) super.getView(position, recycled, parent);
                boolean selected = getItem(position).contentEquals(anchor.getText());
                item.setTextColor(INK);
                item.setTextSize(16);
                item.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
                item.setBackground(ripple(context, selected ? PILL : Color.WHITE, 0, 0, false));
                item.setMinimumHeight(dp(context, 48));
                return item;
            }
        });
        popup.setOnItemClickListener((parent, view, position, id) -> {
            String value = items.get(position);
            popup.dismiss();
            anchor.setText(value);
            select.accept(value);
        });
        anchor.setOnClickListener(view -> {
            popup.setWidth(anchor.getWidth());
            popup.show();
            popup.setSelection(items.indexOf(anchor.getText().toString()));
        });
        anchor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {}
            @Override public void onViewDetachedFromWindow(View view) { popup.dismiss(); }
        });
        return anchor;
    }

    private static void configure(TextView control, String label, int size) {
        Context context = control.getContext();
        control.setText(label);
        control.setTextSize(size);
        control.setAllCaps(false);
        control.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        control.setGravity(Gravity.CENTER);
        control.setMinHeight(dp(context, 48));
        control.setMinimumHeight(dp(context, 48));
        control.setMinWidth(0);
        control.setMinimumWidth(0);
        control.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
        control.setStateListAnimator(null);
        control.setElevation(0);
    }

    private static RippleDrawable ripple(Context context, int fill, int radius, int stroke, boolean dark) {
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x35ffffff : 0x20171717),
            shape(context, fill, radius, stroke), null);
    }

    private static GradientDrawable shape(Context context, int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radius));
        if (stroke != 0) drawable.setStroke(dp(context, 1), stroke);
        return drawable;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static final class Chevron extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int size;

        Chevron(Context context) {
            size = dp(context, 20);
            paint.setColor(0xff666666);
            paint.setStrokeWidth(dp(context, 2));
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }

        @Override public void draw(Canvas canvas) {
            float x = getBounds().exactCenterX();
            float y = getBounds().exactCenterY();
            float offset = size / 5f;
            canvas.drawLine(x - offset, y - offset / 2, x, y + offset / 2, paint);
            canvas.drawLine(x, y + offset / 2, x + offset, y - offset / 2, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
