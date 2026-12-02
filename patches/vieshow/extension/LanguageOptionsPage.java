package vieshow.english.extension;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

final class LanguageOptionsPage extends MemberPageView {
    private final boolean english;

    LanguageOptionsPage(Activity activity) {
        this(activity, LanguageSettings.isEnglish(activity));
    }

    private LanguageOptionsPage(Activity activity, boolean english) {
        super(activity, english ? "Language options" : "語言選項", english ? "Back" : "返回");
        this.english = english;

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(VERTICAL);
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        addView(scroll, new LayoutParams(-1, 0, 1));

        section(body, label("Interface language", "介面語言"));
        RadioGroup choices = new RadioGroup(activity);
        choices.setOrientation(RadioGroup.HORIZONTAL);
        choices.setPadding(dp(16), dp(12), dp(16), dp(12));
        RadioButton englishChoice = option(choices, "English");
        RadioButton chineseChoice = option(choices, "繁體中文");
        body.addView(choices, new LayoutParams(-1, -2));
        divider(body);
        choices.check(english ? englishChoice.getId() : chineseChoice.getId());

        TextView note = text(label("Applying a different language will reload Vie Show.",
            "套用其他語言後，威秀影城會重新載入。"), 14, SECONDARY, false);
        note.setPadding(dp(16), dp(12), dp(16), dp(20));
        body.addView(note);

        section(body, label("Diagnostics", "診斷"));
        String logLabel = label("Last page log", "最近網頁記錄");
        Button log = new Button(activity);
        VieShowControls.styleAction(log, logLabel, false);
        log.setOnClickListener(view -> WebPageEnglish.showReport(activity, LanguageSettings.lastReport(activity)));
        LayoutParams logSize = new LayoutParams(-1, -2);
        logSize.setMargins(dp(16), dp(12), dp(16), dp(12));
        body.addView(log, logSize);
        divider(body);

        Button apply = VieShowControls.action(activity, label("Apply and reload", "套用並重新載入"));
        apply.setOnClickListener(view -> {
            boolean selectedEnglish = choices.getCheckedRadioButtonId() == englishChoice.getId();
            if (selectedEnglish != english && LanguageSettings.reload(activity, selectedEnglish)) close();
        });
        LayoutParams applySize = new LayoutParams(-1, -2);
        applySize.setMargins(dp(16), dp(8), dp(16), dp(16));
        addView(apply, applySize);
        apply.setEnabled(false);
        choices.setOnCheckedChangeListener((group, id) -> apply.setEnabled((id == englishChoice.getId()) != english));
    }

    private RadioButton option(RadioGroup choices, String title) {
        RadioButton radio = VieShowControls.languagePill(activity, title);
        radio.setId(View.generateViewId());
        RadioGroup.LayoutParams size = new RadioGroup.LayoutParams(0, -2, 1);
        if (choices.getChildCount() > 0) size.setMarginStart(dp(8));
        choices.addView(radio, size);
        return radio;
    }

    private void section(LinearLayout parent, String name) {
        TextView header = text(name, 14, SECONDARY, true);
        header.setPadding(dp(16), dp(10), dp(16), dp(10));
        header.setBackgroundColor(0xfff2f2f2);
        if (Build.VERSION.SDK_INT >= 28) header.setAccessibilityHeading(true);
        parent.addView(header, new LayoutParams(-1, -2));
    }

    private String label(String en, String zh) {
        return english ? en : zh;
    }

}
