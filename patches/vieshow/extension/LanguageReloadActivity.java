package vieshow.english.extension;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.os.RemoteException;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

public final class LanguageReloadActivity extends Activity {
    private static final int INK = 0xff171717;

    private boolean selectedEnglish;
    private boolean launched;
    private boolean watching;
    private int callerPid;
    private IBinder callerToken;
    private FrameLayout root;
    private final IBinder.DeathRecipient callerDeath = () -> runOnUiThread(this::launchVieShow);

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Bundle options = getIntent().getExtras();
        if (options == null || !options.containsKey(LanguageSettings.START_ENGLISH)) {
            finish();
            return;
        }
        selectedEnglish = options.getBoolean(LanguageSettings.START_ENGLISH);
        callerPid = options.getInt(LanguageSettings.CALLER_PID);
        callerToken = options.getBinder(LanguageSettings.CALLER_TOKEN);
        if (!LanguageSettings.preferences(this).edit().putBoolean("english", selectedEnglish).commit()) {
            Toast.makeText(this, selectedEnglish ? "Could not save the language." : "無法儲存語言。", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.WHITE);
        setContentView(root);
        showReload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (root != null && !watching && !launched) root.postDelayed(this::restartMainProcess, 180);
    }

    @Override
    protected void onDestroy() {
        if (watching && callerToken != null) callerToken.unlinkToDeath(callerDeath, 0);
        super.onDestroy();
    }

    private void showReload() {
        root.removeAllViews();
        LinearLayout status = column();
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(16), dp(16), dp(16), dp(16));
        root.addView(status, new FrameLayout.LayoutParams(-1, -1));
        ProgressBar progress = new ProgressBar(this);
        progress.setIndeterminateTintList(ColorStateList.valueOf(INK));
        status.addView(progress, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView message = text(selectedEnglish ? "Applying language…" : "正在套用語言…", 17, INK);
        message.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams caption = new LinearLayout.LayoutParams(-1, -2);
        caption.topMargin = dp(16);
        status.addView(message, caption);
        Button retry = VieShowControls.action(this, selectedEnglish ? "Reopen Vie Show" : "重新開啟威秀影城");
        retry.setVisibility(View.GONE);
        LinearLayout.LayoutParams retryLayout = new LinearLayout.LayoutParams(-2, -2);
        retryLayout.topMargin = dp(16);
        status.addView(retry, retryLayout);
        retry.setOnClickListener(view -> {
            if (callerToken != null && callerToken.isBinderAlive() && callerPid > 0) {
                Process.killProcess(callerPid);
            } else {
                launchVieShow();
            }
        });
        root.postDelayed(() -> {
            if (!launched && !isDestroyed()) retry.setVisibility(View.VISIBLE);
        }, 3200);
    }

    private void restartMainProcess() {
        if (watching || launched || isFinishing() || isDestroyed()) return;
        if (callerToken == null || callerPid <= 0 || callerPid == Process.myPid()) {
            launchVieShow();
            return;
        }
        try {
            callerToken.linkToDeath(callerDeath, 0);
            watching = true;
        } catch (RemoteException alreadyStopped) {
            launchVieShow();
            return;
        }
        Process.killProcess(callerPid);
    }

    private void launchVieShow() {
        if (launched || isFinishing() || isDestroyed()) return;
        launched = true;
        ComponentName component = new ComponentName(getPackageName(), LanguageSettings.MAIN_ACTIVITY);
        try {
            startActivity(Intent.makeRestartActivityTask(component));
            finish();
        } catch (RuntimeException error) {
            launched = false;
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

}
