package de.smartcomfort.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Change the two wellness videos (opened from the Control Center). Accepts any usual YouTube link or a bare
 * video id. Typing is easiest with the phone keyboard of the Google TV app (paste works there) or by voice.
 * An empty field means: open a YouTube search for the topic instead.
 */
public class WellnessLinksActivity extends Activity {
    private final EditText[] fields = new EditText[2];
    private TextView info;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(120), dp(64), dp(120), dp(40));
        col.setBackgroundColor(Color.rgb(10, 12, 15));

        TextView title = text(30, HomeActivity.IVORY, "sans-serif-light");
        title.setText("Wellness-Videos");
        col.addView(title);
        TextView sub = text(13, HomeActivity.CHAMPAGNE, "sans-serif");
        sub.setLetterSpacing(0.1f);
        sub.setText("YOUTUBE-LINK ODER VIDEO-ID · LEER = YOUTUBE-SUCHE");
        col.addView(sub, lp(dp(6), dp(28)));

        for (int i = 0; i < 2; i++) {
            TextView l = text(15, HomeActivity.IVORY_DIM, "sans-serif-light");
            l.setText(i == 0 ? "Stretching (07–18 Uhr)" : "Meditation (18–07 Uhr)");
            col.addView(l, lp(dp(10), dp(8)));
            EditText e = new EditText(this);
            e.setSingleLine(true);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
            e.setImeOptions(i == 0 ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
            e.setTextColor(HomeActivity.IVORY);
            e.setHintTextColor(HomeActivity.IVORY_FAINT);
            e.setHint("https://www.youtube.com/watch?v=…");
            e.setTextSize(16);
            e.setPadding(dp(18), dp(12), dp(18), dp(12));
            e.setText(Wellness.link(this, i));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            bg.setColor(Color.argb(30, 255, 255, 255));
            e.setBackground(bg);
            e.setOnFocusChangeListener((v, has) -> bg.setStroke(Math.max(1, dp(1)), has ? HomeActivity.CHAMPAGNE : Color.TRANSPARENT));
            fields[i] = e;
            col.addView(e, lp(0, dp(6)));
        }

        LinearLayout buttons = new LinearLayout(this);
        buttons.addView(button("Speichern", this::save));
        TextView back = button("Abbrechen", this::finish);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.setMarginStart(dp(16));
        buttons.addView(back, bl);
        col.addView(buttons, lp(dp(28), 0));

        info = text(13, HomeActivity.IVORY_FAINT, "sans-serif-light");
        info.setText("Tipp: In der Google-TV-App auf dem Handy die Tastatur öffnen, dort lässt sich ein Link einfügen.");
        col.addView(info, lp(dp(20), 0));
        setContentView(col);
        fields[0].requestFocus();
    }

    private void save() {
        for (int i = 0; i < 2; i++) {
            String v = fields[i].getText().toString().trim();
            if (!v.isEmpty() && Wellness.videoId(v) == null) {
                info.setTextColor(Color.rgb(230, 150, 130));
                info.setText((i == 0 ? "Stretching" : "Meditation") + ": kein YouTube-Video erkannt.");
                fields[i].requestFocus();
                return;
            }
        }
        for (int i = 0; i < 2; i++) Wellness.setLink(this, i, fields[i].getText().toString());
        Controller.log(this, "Wellness-Videos geändert");
        finish();
    }

    private TextView button(String label, Runnable r) {
        TextView t = text(15, HomeActivity.IVORY, "sans-serif");
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(28), dp(12), dp(28), dp(12));
        t.setFocusable(true);
        t.setClickable(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(22));
        bg.setColor(Color.argb(26, 255, 255, 255));
        t.setBackground(bg);
        t.setOnFocusChangeListener((v, has) -> {
            bg.setColor(has ? Color.argb(60, 238, 222, 190) : Color.argb(26, 255, 255, 255));
            bg.setStroke(Math.max(1, dp(1)), has ? HomeActivity.CHAMPAGNE : Color.TRANSPARENT);
        });
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private TextView text(float sp, int color, String family) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        return t;
    }

    private LinearLayout.LayoutParams lp(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, top, 0, bottom);
        return p;
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
