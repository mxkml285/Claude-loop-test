package de.smartcomfort.app;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.Locale;

/**
 * Own voice commands on top of "Hey Google": the Assistant (com.google.android.katniss) shows the
 * recognised sentence on screen. Only that window's text is read here (the accessibility config limits
 * events to the Google TV launcher and the Assistant). Nothing is stored or sent anywhere.
 *
 * When the shown sentence is one of our commands and stays the same for a moment (the final result),
 * the command runs and the Assistant is closed with Back, so its own search or YouTube answer goes away.
 */
final class VoiceListener {
    static final String TAG = "SmartComfortVoice";
    static final String ASSISTANT = "com.google.android.katniss";
    static final long STABLE_MS = 450;

    interface Actions {
        void ps5();
        void tv();
        void redMode(boolean on);
        void eyeCare(boolean on);
        void controlCenter();
    }

    private final AccessibilityService s;
    private final Actions a;
    private final Handler h = new Handler(Looper.getMainLooper());
    private String last = "";
    private long doneAt;

    VoiceListener(AccessibilityService s, Actions a) { this.s = s; this.a = a; }

    void onEvent(AccessibilityEvent ev) {
        StringBuilder sb = new StringBuilder();
        for (CharSequence t : ev.getText()) if (t != null) sb.append(t).append(' ');
        AccessibilityNodeInfo n = ev.getSource();
        if (n != null) { collect(n, sb, 0); }
        String text = sb.toString().trim();
        if (text.isEmpty() || text.equals(last)) return;
        last = text;
        Log.d(TAG, "Assistant: " + text);
        h.removeCallbacks(check);
        h.postDelayed(check, STABLE_MS);
    }

    private static void collect(AccessibilityNodeInfo n, StringBuilder sb, int depth) {
        if (depth > 6) return;
        CharSequence t = n.getText();
        if (t != null) sb.append(t).append(' ');
        for (int i = 0; i < n.getChildCount() && i < 20; i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c != null) collect(c, sb, depth + 1);
        }
    }

    private final Runnable check = new Runnable() {
        @Override public void run() {
            String t = last;
            Runnable cmd = match(t);
            if (cmd == null) return;
            // One command per sentence: Google's results page repeats the sentence, ignore it for a while.
            if (System.currentTimeMillis() - doneAt < 4_000) return;
            doneAt = System.currentTimeMillis();
            Log.i(TAG, "Befehl erkannt: " + t);
            // Close the Assistant (its own answer is not wanted), then run ours. Back is only sent while the
            // Assistant itself is the active window, so a playing app is never left by accident.
            closeAssistant();
            h.postDelayed(cmd, 350);
            h.postDelayed(VoiceListener.this::closeAssistant, 1_200);   // its search page, if it came anyway
        }
    };

    private void closeAssistant() {
        AccessibilityNodeInfo root = s.getRootInActiveWindow();
        CharSequence pkg = root == null ? null : root.getPackageName();
        Log.d(TAG, "aktives Fenster " + pkg);
        if (pkg != null && ASSISTANT.contentEquals(pkg)) s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
    }

    /** Our sentences, tolerant of how Google writes them ("red Note", "Reh Mode", "Ei Care"). */
    Runnable match(String raw) {
        String t = " " + raw.toLowerCase(Locale.GERMAN).replaceAll("[^a-zäöüß0-9 ]", " ").replaceAll("\\s+", " ") + " ";
        boolean off = t.contains("deaktivier") || t.contains(" aus ") || t.contains("ausschalten") || t.contains("abschalten");
        boolean on = !off && (t.contains("aktivier") || t.contains(" an ") || t.contains(" ein ") || t.contains("einschalten") || t.contains("anschalten"));

        if (t.contains("playstation") || t.contains("play station") || t.contains(" ps5 ") || t.contains(" ps 5 ")) {
            return off ? null : a::ps5;
        }
        if (t.contains("control center") || t.contains("controlcenter") || t.contains("kontrollzentrum") || t.contains("control centre")) {
            return a::controlCenter;
        }
        boolean red = t.matches(".* (red|rät|reh|rad|rot|redd|rett) ?(mode|mod|modus|note|mood|moment|nord) .*")
                || t.contains("redmode") || t.contains("rotlicht");
        if (red && (on || off)) return () -> a.redMode(on);
        boolean eye = t.matches(".* (eye|ei|ai|ey|i|e|eiy) ?(care|kea|kehr|ker|kare|cair|chair) .*")
                || t.matches(".* (eyecare|icare|ikea|eicare|aicare|icar|eiker|aiker|ikare) .*") || t.contains("augenschutz");
        if (eye && (on || off)) return () -> a.eyeCare(on);
        if ((t.contains(" öffne ") || t.contains(" starte ") || t.startsWith(" öffne")) && (t.contains(" fernsehen ") || t.contains(" fernseher ") || t.contains(" tv "))) {
            return a::tv;
        }
        return null;
    }
}
