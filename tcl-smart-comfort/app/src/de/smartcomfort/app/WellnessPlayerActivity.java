package de.smartcomfort.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

/**
 * Full-screen YouTube video through the official embedded (IFrame) player. Remote: OK / Play-Pause =
 * play or pause, left/right = 10 s back/forward, Back = start page. If the player reports an error
 * (embedding not allowed, video gone) or is not ready within 15 s, the same video opens in the YouTube
 * app instead. Only the start page opens this; nothing plays on the start page itself.
 */
public class WellnessPlayerActivity extends Activity {
    static final String EXTRA_ID = "id", EXTRA_TITLE = "title";
    static final String TAG = Wellness.TAG;
    static final long READY_TIMEOUT_MS = 15_000;
    /** Page origin the embedded player sees (sent as origin and referrer; YouTube rejects embeds without one). */
    static final String ORIGIN = "https://smartcomfort.app";

    private final Handler h = new Handler(Looper.getMainLooper());
    private WebView web;
    private String id;
    private boolean ready, fellBack;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getStringExtra(EXTRA_ID);
        if (id == null || !id.matches("[A-Za-z0-9_-]{11}")) { finish(); return; }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.setFocusable(false);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(), "Host");
        setContentView(web);

        String html = "<!doctype html><html><head><meta name=viewport content='width=device-width,initial-scale=1'>"
                + "<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}"
                + "#p,iframe{position:fixed;left:0;top:0;width:100%;height:100%;border:0}</style></head><body>"
                + "<div id=p></div><script>"
                + "var player;"
                + "function onYouTubeIframeAPIReady(){player=new YT.Player('p',{videoId:'" + id + "',"
                + "playerVars:{autoplay:1,playsinline:1,rel:0,modestbranding:1,controls:1,iv_load_policy:3,origin:'" + ORIGIN + "',widget_referrer:'" + ORIGIN + "/'},"
                + "events:{onReady:function(e){e.target.playVideo();Host.ready();},"
                + "onError:function(e){Host.error(e.data);},"
                + "onStateChange:function(e){Host.state(e.data);}}});}"
                + "function toggle(){if(!player)return;player.getPlayerState()==1?player.pauseVideo():player.playVideo();}"
                + "function seek(d){if(!player)return;player.seekTo(Math.max(0,player.getCurrentTime()+d),true);}"
                + "</script><script src='https://www.youtube.com/iframe_api'></script></body></html>";
        // A real https origin: the embedded player needs one (it rejects pages without origin/referrer).
        web.loadDataWithBaseURL(ORIGIN + "/", html, "text/html", "utf-8", null);
        h.postDelayed(timeout, READY_TIMEOUT_MS);
        Log.i(TAG, "Player startet " + id);
    }

    private final Runnable timeout = () -> { if (!ready) fallback("nicht bereit nach 15 s"); };

    private void fallback(String why) {
        if (fellBack || isFinishing()) return;
        fellBack = true;
        Log.w(TAG, "Eingebetteter Player: " + why + " -> YouTube-App");
        Wellness.openInYouTubeApp(this, id);
        finish();
    }

    final class Bridge {
        @JavascriptInterface public void ready() { ready = true; Log.i(TAG, "Player bereit"); }
        @JavascriptInterface public void error(int code) { h.post(() -> fallback("Fehler " + code)); }
        @JavascriptInterface public void state(int s) { Log.d(TAG, "Player-Status " + s); }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Red Mode: TCL's filter covers a video plane; a video drawn inside the page is tinted here.
        RedMode.tint(this, web);
        if (web != null) web.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (web != null) web.onPause();
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (web != null) { web.loadUrl("about:blank"); web.destroy(); }
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
                if (down && e.getRepeatCount() == 0) js("toggle()");
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_MEDIA_REWIND:
                if (down) js("seek(-10)");
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                if (down) js("seek(10)");
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return true;
            default:
                return super.dispatchKeyEvent(e);   // Back closes, volume etc. as usual
        }
    }

    private void js(String code) {
        if (web != null) web.evaluateJavascript(code, null);
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
