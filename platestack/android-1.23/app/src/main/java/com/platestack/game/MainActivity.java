package com.platestack.game;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;

import com.google.android.gms.games.LeaderboardsClient;
import com.google.android.gms.games.PlayGames;

/**
 * Platestack: the game itself is assets/index.html, shown full screen in a WebView.
 * This shell supplies what a web page cannot rely on: the gravity sensor, vibration,
 * a screen that stays awake, and a locked portrait full-screen window.
 */
public class MainActivity extends Activity implements SensorEventListener {

    private WebView web;
    private SensorManager sensors;
    private Sensor gravity;
    private boolean rawAccelerometer;
    private final float[] smooth = new float[3];
    private volatile float tiltX, tiltY;
    private volatile boolean haveReading;
    private boolean playGames;                 // real Play Games IDs are present
    private volatile boolean playGamesSignedIn;
    private Shop shop;

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0705);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);               // keeps the best score
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");

        shop = new Shop(this, () -> web.evaluateJavascript("window.__shop&&window.__shop()", null));

        playGames = App.playGamesConfigured(this);
        if (playGames) {                       // v2 signs the player in automatically at launch; we just read the result
            PlayGames.getGamesSignInClient(this).isAuthenticated().addOnCompleteListener(t ->
                    playGamesSignedIn = t.isSuccessful() && t.getResult().isAuthenticated());
        }

        sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensors != null) {
            gravity = sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if (gravity == null) {
                gravity = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                rawAccelerometer = true;
            }
        }
    }

    /** Called from the game's JavaScript. */
    private final class Bridge {
        @JavascriptInterface
        public String getTilt() {
            return tiltX + "," + tiltY;
        }

        @JavascriptInterface
        public boolean hasSensor() {
            return haveReading;
        }

        /** "1|price" when the extra waiters are unlocked, "0|price" when not. */
        @JavascriptInterface
        public String shopState() {
            return shop == null ? "0|" : shop.state();
        }

        @JavascriptInterface
        public void shopBuy() {
            runOnUiThread(() -> {
                if (shop != null) shop.buy();
            });
        }

        @JavascriptInterface
        public boolean pgsReady() {
            return playGames;
        }

        /** "wallet,highestTower,platesBroken" for this Google account. Play Games keeps each player's highest value. */
        @JavascriptInterface
        public void pgsSubmit(String csv) {
            if (!playGames || !playGamesSignedIn) return;
            try {
                String[] p = csv.split(",");
                final long wallet = Long.parseLong(p[0].trim()), tower = Long.parseLong(p[1].trim()), broken = Long.parseLong(p[2].trim());
                runOnUiThread(() -> {
                    try {
                        LeaderboardsClient lc = PlayGames.getLeaderboardsClient(MainActivity.this);
                        submit(lc, R.string.leaderboard_wallet, wallet);
                        submit(lc, R.string.leaderboard_highest_tower, tower);
                        submit(lc, R.string.leaderboard_plates_broken, broken);
                    } catch (Exception ignored) {
                    }
                });
            } catch (Exception ignored) {
            }
        }

        /** Opens Google's own leaderboard screen, signing in first if needed. */
        @JavascriptInterface
        public void pgsShow() {
            if (!playGames) return;
            runOnUiThread(() -> {
                if (playGamesSignedIn) {
                    showLeaderboards();
                    return;
                }
                PlayGames.getGamesSignInClient(MainActivity.this).signIn().addOnCompleteListener(t -> {
                    playGamesSignedIn = t.isSuccessful() && t.getResult().isAuthenticated();
                    if (playGamesSignedIn) showLeaderboards();
                    else Toast.makeText(MainActivity.this, "Sign in to Google Play Games to see world rankings", Toast.LENGTH_LONG).show();
                });
            });
        }

        /** Pattern as "vibrate,pause,vibrate,..." in milliseconds. */
        @JavascriptInterface
        public void vibrate(String pattern) {
            try {
                String[] parts = pattern.split(",");
                long[] timings = new long[parts.length + 1];
                timings[0] = 0;
                for (int i = 0; i < parts.length; i++) {
                    timings[i + 1] = Math.max(0L, Math.min(1000L, (long) Float.parseFloat(parts[i].trim())));
                }
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v == null || !v.hasVibrator()) return;
                if (Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(VibrationEffect.createWaveform(timings, -1));
                } else {
                    v.vibrate(timings, -1);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void submit(LeaderboardsClient lc, int idRes, long score) {
        String id = getString(idRes).trim();
        if (id.isEmpty() || id.startsWith("REPLACE")) return;
        lc.submitScore(id, Math.max(0L, score));    // Play Games scores cannot be negative
    }

    private void showLeaderboards() {
        PlayGames.getLeaderboardsClient(this).getAllLeaderboardsIntent()
                .addOnSuccessListener(intent -> startActivityForResult(intent, 9004));
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        float x = e.values[0], y = e.values[1], z = e.values[2];
        if (rawAccelerometer) {                      // light low-pass on the raw accelerometer
            smooth[0] += 0.2f * (x - smooth[0]);
            smooth[1] += 0.2f * (y - smooth[1]);
            smooth[2] += 0.2f * (z - smooth[2]);
            x = smooth[0];
            y = smooth[1];
            z = smooth[2];
        }
        float m = (float) Math.sqrt(x * x + y * y + z * z);
        if (m < 3f) return;
        // Screen up and flat = (0,0). Right edge lowered = +x. Bottom edge lowered = +y.
        tiltX = -x / m;
        tiltY = y / m;
        haveReading = true;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensors != null && gravity != null) {
            sensors.registerListener(this, gravity, SensorManager.SENSOR_DELAY_GAME);
        }
        web.onResume();
        if (shop != null) shop.refresh();
        web.evaluateJavascript("window.__appPause&&window.__appPause(false)", null);
    }

    @Override
    protected void onPause() {
        web.evaluateJavascript("window.__appPause&&window.__appPause(true)", null);
        web.onPause();
        if (sensors != null) sensors.unregisterListener(this);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }
}
