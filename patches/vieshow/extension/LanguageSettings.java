package vieshow.english.extension;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.util.Log;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;

public final class LanguageSettings {
    private static final String OPEN_PAGE = "VieShowEnglish.openLanguageOptions";
    private static final String DEFAULT_ASSET = "vieshow-language-default.txt";
    private static final String ENGLISH_LIBRARY = "libapp_vieshow_english.so";
    static final String MAIN_ACTIVITY = "com.vieshow.vscinemas.MainActivity";
    static final String START_ENGLISH = "vieshow.startEnglish";
    static final String CALLER_PID = "vieshow.callerPid";
    static final String CALLER_TOKEN = "vieshow.callerToken";
    private static final Binder PROCESS_TOKEN = new Binder();
    private static WeakReference<Activity> activeActivity = new WeakReference<>(null);
    private static String pickerFailure;

    private LanguageSettings() {}

    public static String selectAotLibrary(Context context, String originalLibrary) {
        return isEnglish(context) ? ENGLISH_LIBRARY : originalLibrary;
    }

    public static void attach(Activity activity) {
        if (MAIN_ACTIVITY.equals(activity.getClass().getName())) activeActivity = new WeakReference<>(activity);
    }

    static Activity mainActivity() {
        Activity activity = activeActivity.get();
        return activity == null || activity.isFinishing() || activity.isDestroyed() ? null : activity;
    }

    public static boolean onPlatformMethod(String method) {
        if (method == null) return false;
        if ("VieShowEnglish.openBenefits".equals(method)) {
            Activity activity = mainActivity();
            if (activity != null) activity.getWindow().getDecorView().post(() -> openPage(activity, true));
            return true;
        }
        if (!OPEN_PAGE.equals(method)) return false;
        Activity activity = mainActivity();
        if (activity != null) activity.getWindow().getDecorView().post(() -> openPage(activity, false));
        return true;
    }

    private static void openPage(Activity activity, boolean benefits) {
        if (activity != mainActivity()) return;
        FrameLayout host = activity.findViewById(android.R.id.content);
        if (host == null || !host.isAttachedToWindow() || host.findViewWithTag(MemberPageView.PAGE_TAG) != null) return;
        MemberPageView page = null;
        try {
            page = benefits ? new BenefitsPage(activity) : new LanguageOptionsPage(activity);
            page.open(host);
        } catch (IOException | RuntimeException | LinkageError error) {
            if (page != null) page.close();
            if (benefits) {
                recordPickerFailure("Open Benefits", error);
                Toast.makeText(activity, "Could not open Benefits.", Toast.LENGTH_LONG).show();
            } else {
                reportPickerFailure(activity, "Open settings", error);
            }
        }
    }

    public static boolean closePage() {
        Activity activity = mainActivity();
        if (activity == null) return false;
        FrameLayout host = activity.findViewById(android.R.id.content);
        if (host == null) return false;
        MemberPageView page = host.findViewWithTag(MemberPageView.PAGE_TAG);
        if (page == null) return false;
        page.close();
        return true;
    }

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("vieshow_patch_language", Context.MODE_PRIVATE);
    }

    static boolean isEnglish(Context context) {
        SharedPreferences preferences = preferences(context);
        if (preferences.contains("english")) return preferences.getBoolean("english", true);
        try (InputStream input = context.getAssets().open(DEFAULT_ASSET)) {
            return input.read() != 'z';
        } catch (IOException ignored) {
            return true;
        }
    }

    static boolean reload(Activity activity, boolean english) {
        if (activity.isFinishing() || activity.isDestroyed()) return false;
        try {
            Bundle options = new Bundle();
            options.putBoolean(START_ENGLISH, english);
            options.putInt(CALLER_PID, Process.myPid());
            options.putBinder(CALLER_TOKEN, PROCESS_TOKEN);
            Intent page = new Intent(activity, LanguageReloadActivity.class);
            page.putExtras(options);
            page.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(page);
            return true;
        } catch (RuntimeException | LinkageError error) {
            reportPickerFailure(activity, "Reload", error);
            return false;
        }
    }

    private static void reportPickerFailure(Activity activity, String step, Throwable error) {
        recordPickerFailure(step, error);
        Toast.makeText(activity, isEnglish(activity)
            ? "Language options could not continue. See Last page log."
            : "無法繼續，請查看最近網頁記錄。", Toast.LENGTH_LONG).show();
    }

    static void recordPickerFailure(String step, Throwable error) {
        StackTraceElement[] frames = error.getStackTrace();
        pickerFailure = step + " failed with " + error.getClass().getSimpleName()
            + (frames.length == 0 ? "" : " at " + frames[0]);
        Log.e("VieShowLanguage", pickerFailure);
    }

    static String lastReport(Activity activity) {
        String pageReport = WebPageEnglish.latestReport(activity);
        return pickerFailure == null ? pageReport : pageReport + "\nLanguage options: " + pickerFailure;
    }

}
