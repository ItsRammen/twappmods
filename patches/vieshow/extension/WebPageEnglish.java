package vieshow.english.extension;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.webkit.WebView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

public final class WebPageEnglish {
    private static final String BENEFITS_PATH = "/ishow/index.aspx";
    private static final String SCRIPT_ASSET = "vieshow-web-english.js";
    private static final Pattern ROUTE_WORDS = Pattern.compile(
        "(?:vie|show|cinemas?|live|tickets?|t2|redeem|points?|reward|login|index|service|"
            + "deposit|app|member|web|sso|auth|callback|account|home|third|party|authorize|"
            + "access|stored|payment|balance|mall|exchange|coupon|voucher|ishow|default|error"
            + "|redirect|product|list|main|mobile|query|gift|store|shopping|welcome|menu|"
            + "rewards|center|detail|details|for|check|result|success|fail|logout|sign|in|out"
            + "|user|page|get|redemption|[._-]){1,16}", Pattern.CASE_INSENSITIVE);
    private static final WeakHashMap<WebView, Trace> traces = new WeakHashMap<>();
    private static Trace latestTrace;
    private static String script;

    private WebPageEnglish() {}

    public static void onLoadRequested(WebView view, String url) {
        if (isIgnoredPage(url)) return;
        traces.remove(view);
        Trace trace = traceFor(view);
        trace.requested = safeAddress(url);
        trace.translation = "Waiting for page start";
    }

    public static void onPageStarted(WebView view, String url) {
        if (isIgnoredPage(url)) return;
        Trace previous = traces.remove(view);
        Trace trace = traceFor(view);
        if (previous != null) trace.requested = previous.requested;
        trace.started = safeAddress(url);
        trace.translation = "Waiting for page finish";
    }

    public static void onPageFinished(WebView view, String url) {
        if (isIgnoredPage(url)) return;
        Trace trace = traceFor(view);
        trace.finished = safeAddress(url);
        if (!isSupportedPage(url)) {
            trace.translation = "Finish URL did not match a supported route";
            return;
        }
        trace.translation = "Waiting to run on WebView";
        boolean posted = view.post(() -> {
            try {
                if (traces.get(view) != trace) return;
                trace.capture(view);
                if (!isSupportedPage(view.getUrl())) {
                    trace.translation = "Current URL did not match a supported route";
                } else if (!LanguageSettings.isEnglish(view.getContext())) {
                    trace.translation = "English mode is off";
                } else {
                    String javascript = readScript(view.getContext());
                    trace.translation = "JavaScript dispatched; waiting for result";
                    view.evaluateJavascript(javascript, value -> trace.translation = scriptResult(value));
                }
            } catch (IOException ignored) {
                trace.translation = "Could not read the translation asset";
            } catch (IllegalStateException ignored) {
                trace.translation = "WebView was unavailable";
            }
        });
        if (!posted) trace.translation = "WebView did not accept the translation task";
    }

    private static boolean isIgnoredPage(String url) {
        return url == null || url.isEmpty() || "about:blank".equalsIgnoreCase(url);
    }

    private static String scriptResult(String value) {
        if (value != null && value.matches("[0-9]{1,9}")) return "Translated on first pass: " + value;
        if ("\"route\"".equals(value)) return "Page guard rejected the document";
        if ("\"body\"".equals(value)) return "Document body was missing";
        if ("\"already\"".equals(value)) return "Translation was already active";
        return "Script returned no diagnostic result";
    }

    private static Trace traceFor(WebView view) {
        Trace trace = traces.computeIfAbsent(view, unused -> new Trace());
        trace.capture(view);
        latestTrace = trace;
        return trace;
    }

    static void showReport(Activity activity, String report) {
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle("Page log")
            .setMessage(report)
            .setNegativeButton("Close", null)
            .setPositiveButton("Copy log", (unused, which) -> {
                ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
                clipboard.setPrimaryClip(ClipData.newPlainText("Vie Show page log", report));
            })
            .show();
        VieShowControls.styleAction(dialog.getButton(AlertDialog.BUTTON_NEGATIVE), "Close", false);
        VieShowControls.styleAction(dialog.getButton(AlertDialog.BUTTON_POSITIVE), "Copy log", true);
        TextView message = dialog.findViewById(android.R.id.message);
        if (message != null) message.setTextIsSelectable(true);
    }

    static String latestReport(Context context) {
        return formatReport(context, latestTrace);
    }

    private static String formatReport(Context context, Trace trace) {
        StringBuilder result = new StringBuilder("Vie Show English page log v0.13.34\nEnglish mode: ")
            .append(LanguageSettings.isEnglish(context) ? "on" : "off");
        if (trace == null) return result.append("\nNo WebView request or callback recorded").toString();
        result.append("\nWebView source: latest WebView activity")
            .append("\nWebView: ").append(trace.viewName)
            .append("\nCurrent address: ").append(trace.address)
            .append("\nCurrent route recognized: ").append(trace.supported ? "yes" : "no")
            .append("\nJavaScript enabled: ").append(trace.javascript ? "yes" : "no");
        return result.append("\nRequested address: ").append(trace.requested == null ? "(none)" : trace.requested)
            .append("\nPage start: ").append(trace.started == null ? "(none)" : trace.started)
            .append("\nPage finish: ").append(trace.finished == null ? "(none)" : trace.finished)
            .append("\nTranslation: ").append(trace.translation).toString();
    }

    static String safeAddress(String url) {
        if (url == null || url.isEmpty()) return "(none)";
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            if (host == null || !"https".equalsIgnoreCase(uri.getScheme())) return "(non-HTTPS or local page)";
            host = host.toLowerCase(Locale.ROOT);
            if (!host.equals("vscinemas.com.tw") && !host.endsWith(".vscinemas.com.tw")) {
                return "(external HTTPS page)";
            }
            if (!host.matches("(?:vscinemas|www|ws|sales|lineapi)(?:\\.vscinemas)?\\.com\\.tw")) host = "[Vie Show subdomain]";
            StringBuilder address = new StringBuilder("https://").append(host);
            if (uri.getPort() != -1) address.append(':').append(uri.getPort());
            String path = uri.getRawPath();
            if (path != null) {
                boolean benefits = "www.vscinemas.com.tw".equals(host) && BENEFITS_PATH.equalsIgnoreCase(path);
                String[] segments = path.split("/", -1);
                for (int index = 1; index < segments.length; index++) {
                    String segment = segments[index];
                    address.append('/');
                    if (segment.isEmpty()) continue;
                    address.append(benefits || (segment.length() <= 40
                        && ROUTE_WORDS.matcher(segment).matches()) ? segment : "[redacted]");
                }
            }
            if (uri.getRawQuery() != null) address.append(" [query hidden]");
            if (uri.getRawFragment() != null) address.append(" [fragment hidden]");
            return address.toString();
        } catch (URISyntaxException ignored) {
            return "(address unavailable)";
        }
    }

    private static final class Trace {
        String viewName;
        String address;
        boolean supported;
        boolean javascript;
        String requested;
        String started;
        String finished;
        String translation;

        void capture(WebView view) {
            viewName = view.getClass().getSimpleName();
            String url = view.getUrl();
            address = safeAddress(url);
            supported = isSupportedPage(url);
            javascript = view.getSettings().getJavaScriptEnabled();
        }
    }

    static boolean isSupportedPage(String url) {
        if (url == null) return false;
        try {
            URI uri = new URI(url);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)) return false;
            String rawPath = uri.normalize().getRawPath();
            if (rawPath == null) return false;
            String path = rawPath.toLowerCase(Locale.ROOT);
            return ("sales.vscinemas.com.tw".equalsIgnoreCase(uri.getHost())
                    && isRedemptionPath(path))
                || ("ws.vscinemas.com.tw".equalsIgnoreCase(uri.getHost())
                    && path.startsWith("/service/vieshowdeposit/"))
                || ("www.vscinemas.com.tw".equalsIgnoreCase(uri.getHost())
                    && BENEFITS_PATH.equals(path));
        } catch (URISyntaxException ignored) {
            return false;
        }
    }

    private static boolean isRedemptionPath(String path) {
        if (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        switch (path) {
            case "/vieshowticket/mobile":
            case "/vieshowtickett2/redeem":
            case "/vieshowtickett2/redeem/login":
            case "/vieshowtickett2/redeempoints":
            case "/livetickett2/redeem":
            case "/livetickett2/redeem/login":
                return true;
            default:
                return false;
        }
    }

    private static String readScript(Context context) throws IOException {
        if (script != null) return script;
        try (InputStream asset = context.getAssets().open(SCRIPT_ASSET);
             InputStreamReader reader = new InputStreamReader(asset, StandardCharsets.UTF_8)) {
            StringBuilder result = new StringBuilder();
            char[] buffer = new char[4096];
            int count;
            while ((count = reader.read(buffer)) != -1) result.append(buffer, 0, count);
            script = result.toString();
            return script;
        }
    }
}
