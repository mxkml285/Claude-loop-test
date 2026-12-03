package de.smartcomfort.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.datasource.FileDataSource;
import androidx.media3.datasource.TransferListener;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.exoplayer.upstream.BandwidthMeter;
import androidx.media3.extractor.mp4.FragmentedMp4Extractor;
import androidx.media3.extractor.mp4.Mp4Extractor;

import java.io.File;
import java.util.Locale;

/**
 * Full-screen playback of a wellness video from the TV's own storage (Media3 ExoPlayer, hardware decoder,
 * no network). Remote: OK / Play-Pause, left/right = 10 s (held down: 30 s steps), up/down shows the
 * controls, Back = start page. The controls fade out after a few seconds while playing. At the end the
 * start page comes back. The picture is a normal video surface, so Eye Care, brightness and the TV's own
 * red channel filter (Red Mode) act on it as in any other app; only the controls are tinted here.
 */
public class WellnessPlayerActivity extends Activity {
    static final String EXTRA_WHICH = "which";
    static final String TAG = Wellness.TAG;
    static final long HIDE_MS = 4_000, STEP_MS = 10_000, FAST_STEP_MS = 30_000, SEEK_DELAY_MS = 250;

    private final Handler h = new Handler(Looper.getMainLooper());
    private int which;
    private File file;
    private ExoPlayer player;
    private FrameLayout root;
    private SurfaceView surface;
    private View controls;
    private Wellness.PlayGlyph glyph;
    private Progress progress;
    private TextView elapsed, remaining;
    private long resumeAt, seekTarget = C.TIME_UNSET;
    private boolean resumePaused, shown;

    private final SharedPreferences.OnSharedPreferenceChangeListener redListener = (prefs, key) -> {
        if ("redOn".equals(key) || "redIntensity".equals(key)) h.post(() -> RedMode.tint(this, controls));
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        which = getIntent().getIntExtra(EXTRA_WHICH, -1);
        file = which >= 0 && which < Wellness.COUNT ? Wellness.file(this, which) : null;
        if (file == null) { finish(); return; }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        surface = new SurfaceView(this);
        root.addView(surface, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        controls = buildControls();
        controls.setAlpha(0f);
        root.addView(controls, new FrameLayout.LayoutParams(-1, dp(210), Gravity.BOTTOM));
        setContentView(root);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (file == null) return;
        Controller.prefs(this).registerOnSharedPreferenceChangeListener(redListener);
        RedMode.tint(this, controls);
        player = new ExoPlayer.Builder(this)
                .setBandwidthMeter(new NoNetwork())
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
                .build();
        player.addListener(listener);
        player.setVideoSurfaceView(surface);
        player.setMediaSource(new ProgressiveMediaSource.Factory(new FileDataSource.Factory(),
                () -> new androidx.media3.extractor.Extractor[]{new Mp4Extractor(), new FragmentedMp4Extractor()})
                .createMediaSource(MediaItem.fromUri(Uri.fromFile(file))), resumeAt);
        player.setPlayWhenReady(!resumePaused);
        player.prepare();
        Log.i(TAG, "Player startet " + file.getName() + " (" + file.length() / 1_000_000 + " MB) bei " + resumeAt / 1000 + " s");
        show();
    }

    /** Another app, HDMI or standby: free the decoder; coming back continues here, paused. */
    @Override
    protected void onStop() {
        super.onStop();
        h.removeCallbacksAndMessages(null);
        if (player == null) return;
        Controller.prefs(this).unregisterOnSharedPreferenceChangeListener(redListener);
        resumeAt = position();
        resumePaused = true;
        seekTarget = C.TIME_UNSET;
        androidx.media3.exoplayer.DecoderCounters n = player.getVideoDecoderCounters();
        if (n != null) Log.i(TAG, "Ende bei " + resumeAt / 1000 + " s, Bilder gezeigt " + n.renderedOutputBufferCount + ", verloren " + n.droppedBufferCount);
        player.release();
        player = null;
    }

    private final Player.Listener listener = new Player.Listener() {
        @Override public void onPlaybackStateChanged(int state) {
            if (state == Player.STATE_READY) update();
            if (state == Player.STATE_ENDED) {
                Log.i(TAG, "Video zu Ende -> Startseite");
                finish();
            }
        }

        @Override public void onIsPlayingChanged(boolean playing) {
            Log.i(TAG, (playing ? "läuft " : "steht ") + (player == null ? "" : player.getCurrentPosition() / 1000 + " s"));
            show();
        }

        @Override public void onVideoSizeChanged(VideoSize v) { fit(v); }

        @Override public void onPlayerError(PlaybackException e) {
            Log.e(TAG, "Wiedergabefehler " + e.getErrorCodeName(), e);
            Toast.makeText(WellnessPlayerActivity.this, Wellness.TITLE[which] + ": Video kann nicht abgespielt werden", Toast.LENGTH_LONG).show();
            finish();
        }
    };

    /** Largest size with the video's own aspect ratio (a 4:3 video keeps black bars). */
    private void fit(VideoSize v) {
        if (v.width == 0 || v.height == 0 || root.getWidth() == 0) return;
        float ar = v.width * v.pixelWidthHeightRatio / v.height;
        int w = root.getWidth(), hgt = root.getHeight();
        if (Math.abs(ar / ((float) w / hgt) - 1f) > 0.01f) {
            if (ar > (float) w / hgt) hgt = Math.round(w / ar); else w = Math.round(hgt * ar);
        }
        surface.setLayoutParams(new FrameLayout.LayoutParams(w, hgt, Gravity.CENTER));
    }

    // ---- Remote

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean first = down && e.getRepeatCount() == 0;
        if (player == null) return super.dispatchKeyEvent(e);
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                if (first) player.setPlayWhenReady(!player.getPlayWhenReady());
                break;
            case KeyEvent.KEYCODE_MEDIA_PLAY:
                if (first) player.setPlayWhenReady(true);
                break;
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
                if (first) player.setPlayWhenReady(false);
                break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_MEDIA_REWIND:
                if (down) seek(-step(e));
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                if (down) seek(step(e));
                break;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                break;
            default:
                return super.dispatchKeyEvent(e);   // Back closes, volume etc. as usual
        }
        if (down) show();
        return true;
    }

    private static long step(KeyEvent e) { return e.getRepeatCount() > 8 ? FAST_STEP_MS : STEP_MS; }

    /** Collects key presses into one jump; the bar follows at once. */
    private void seek(long delta) {
        long dur = player.getDuration();
        if (dur == C.TIME_UNSET) return;
        seekTarget = Math.max(0, Math.min(Math.max(0, dur - 2_000), position() + delta));
        h.removeCallbacks(commitSeek);
        h.postDelayed(commitSeek, SEEK_DELAY_MS);
        update();
    }

    private final Runnable commitSeek = () -> {
        if (player != null && seekTarget != C.TIME_UNSET) player.seekTo(seekTarget);
        seekTarget = C.TIME_UNSET;
    };

    private long position() { return seekTarget != C.TIME_UNSET ? seekTarget : player.getCurrentPosition(); }

    // ---- Controls

    private void show() {
        if (!shown) {
            shown = true;
            controls.animate().alpha(1f).setDuration(220).start();
        }
        h.removeCallbacks(hide);
        h.removeCallbacks(ticker);
        ticker.run();
        h.postDelayed(hide, HIDE_MS);
    }

    private final Runnable hide = () -> {
        if (player == null || !player.getPlayWhenReady()) return;   // paused: stays visible
        shown = false;
        controls.animate().alpha(0f).setDuration(420).start();
    };

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!shown || player == null) return;
            update();
            h.postDelayed(this, 500);
        }
    };

    private void update() {
        if (player == null) return;
        long pos = position(), dur = player.getDuration();
        glyph.setPause(player.getPlayWhenReady());
        elapsed.setText(time(pos));
        remaining.setText(dur == C.TIME_UNSET ? "" : "−" + time(Math.max(0, dur - pos)));
        progress.set(dur <= 0 ? 0f : (float) pos / dur);
    }

    private static String time(long ms) {
        long s = ms / 1000;
        return s >= 3600 ? String.format(Locale.GERMANY, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format(Locale.GERMANY, "%d:%02d", s / 60, s % 60);
    }

    private View buildControls() {
        int accent = Wellness.ACCENT[which];
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.BOTTOM);
        col.setPadding(dp(60), 0, dp(60), dp(38));
        col.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{Color.argb(235, 5, 6, 8), Color.argb(165, 5, 6, 8), Color.TRANSPARENT}));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(this);
        glyph = new Wellness.PlayGlyph(HomeActivity.IVORY, Math.max(1, dp(1f)));
        iv.setImageDrawable(glyph);
        head.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(25, HomeActivity.IVORY, "sans-serif-light");
        title.setText(Wellness.TITLE[which]);
        TextView sub = text(10, accent, "sans-serif");
        sub.setLetterSpacing(0.24f);
        sub.setText(Wellness.SUBTITLE[which]);
        texts.addView(title);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
        sl.topMargin = dp(6);
        texts.addView(sub, sl);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = dp(18);
        head.addView(texts, tl);
        col.addView(head);

        progress = new Progress(accent);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, dp(14));
        pl.topMargin = dp(16);
        col.addView(progress, pl);

        LinearLayout times = new LinearLayout(this);
        elapsed = text(13, HomeActivity.IVORY, "sans-serif-light");
        remaining = text(13, HomeActivity.IVORY, "sans-serif-light");
        remaining.setGravity(Gravity.END);
        times.addView(elapsed, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(remaining, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-1, -2);
        ml.topMargin = dp(6);
        col.addView(times, ml);
        return col;
    }

    private TextView text(float sp, int color, String family) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    /** Hairline track with a small knob. */
    private final class Progress extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int accent;
        private float value;

        Progress(int accent) { super(WellnessPlayerActivity.this); this.accent = accent; }

        void set(float v) { value = Math.max(0f, Math.min(1f, v)); invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float r = dp(4.5f), y = getHeight() / 2f, x = r + (getWidth() - 2 * r) * value;
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(2));
            p.setColor(Color.argb(90, 255, 255, 255));
            c.drawLine(r, y, getWidth() - r, y, p);
            p.setColor(accent);
            c.drawLine(r, y, x, y, p);
            p.setColor(HomeActivity.IVORY);
            c.drawCircle(x, y, r, p);
        }
    }

    /** Local files only: ExoPlayer must not look at the network (the app has no network permission). */
    private static final class NoNetwork implements BandwidthMeter {
        @Override public long getBitrateEstimate() { return 100_000_000; }
        @Override public TransferListener getTransferListener() { return null; }
        @Override public void addEventListener(Handler h, EventListener l) { }
        @Override public void removeEventListener(EventListener l) { }
    }
}
