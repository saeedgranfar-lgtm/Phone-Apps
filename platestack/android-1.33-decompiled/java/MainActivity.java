package com.platestack.game;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;
import com.google.android.gms.games.AchievementsClient;
import com.google.android.gms.games.AuthenticationResult;
import com.google.android.gms.games.LeaderboardsClient;
import com.google.android.gms.games.PlayGames;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.function.Consumer;

/* loaded from: classes2.dex */
public class MainActivity extends Activity implements SensorEventListener {
    private Ads ads;
    private Sensor gravity;
    private volatile boolean haveReading;
    private boolean playGames;
    private volatile boolean playGamesSignedIn;
    private boolean rawAccelerometer;
    private SensorManager sensors;
    private Shop shop;
    private final float[] smooth = new float[3];
    private volatile float tiltX;
    private volatile float tiltY;
    private WebView web;

    @Override // android.hardware.SensorEventListener
    public void onAccuracyChanged(Sensor sensor, int i) {
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(128);
        WebView webView = new WebView(this);
        this.web = webView;
        webView.setBackgroundColor(-16054523);
        this.web.setOverScrollMode(2);
        WebSettings settings = this.web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        this.web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(this.web);
        this.web.loadUrl("file:///android_asset/index.html");
        this.shop = new Shop(this, new Runnable() { // from class: com.platestack.game.MainActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onCreate$0();
            }
        });
        Ads ads = new Ads(this, this.shop, new Runnable() { // from class: com.platestack.game.MainActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onCreate$1();
            }
        });
        this.ads = ads;
        ads.start();
        boolean zPlayGamesConfigured = App.playGamesConfigured(this);
        this.playGames = zPlayGamesConfigured;
        if (zPlayGamesConfigured) {
            PlayGames.getGamesSignInClient(this).isAuthenticated().addOnCompleteListener(new OnCompleteListener() { // from class: com.platestack.game.MainActivity$$ExternalSyntheticLambda2
                @Override // com.google.android.gms.tasks.OnCompleteListener
                public final void onComplete(Task task) {
                    this.f$0.lambda$onCreate$2(task);
                }
            });
        }
        SensorManager sensorManager = (SensorManager) getSystemService("sensor");
        this.sensors = sensorManager;
        if (sensorManager != null) {
            Sensor defaultSensor = sensorManager.getDefaultSensor(9);
            this.gravity = defaultSensor;
            if (defaultSensor == null) {
                this.gravity = this.sensors.getDefaultSensor(1);
                this.rawAccelerometer = true;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        this.web.evaluateJavascript("window.__shop&&window.__shop()", null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        this.web.evaluateJavascript("window.__adDone&&window.__adDone()", null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(Task task) {
        this.playGamesSignedIn = task.isSuccessful() && ((AuthenticationResult) task.getResult()).isAuthenticated();
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class Bridge {
        private Bridge() {
        }

        @JavascriptInterface
        public String getTilt() {
            return MainActivity.this.tiltX + "," + MainActivity.this.tiltY;
        }

        @JavascriptInterface
        public boolean hasSensor() {
            return MainActivity.this.haveReading;
        }

        @JavascriptInterface
        public String shopState() {
            return MainActivity.this.shop == null ? "0|" : MainActivity.this.shop.state();
        }

        @JavascriptInterface
        public void shopBuy() {
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$shopBuy$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$shopBuy$0() {
            if (MainActivity.this.shop != null) {
                MainActivity.this.shop.buy();
            }
        }

        @JavascriptInterface
        public boolean adMaybe() {
            return MainActivity.this.ads != null && MainActivity.this.ads.maybeShow();
        }

        @JavascriptInterface
        public boolean adPrivacyRequired() {
            return MainActivity.this.ads != null && MainActivity.this.ads.privacyOptionsRequired();
        }

        @JavascriptInterface
        public void adPrivacy() {
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$adPrivacy$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$adPrivacy$1() {
            if (MainActivity.this.ads != null) {
                MainActivity.this.ads.showPrivacyOptions();
            }
        }

        @JavascriptInterface
        public boolean pgsReady() {
            return MainActivity.this.playGames;
        }

        @JavascriptInterface
        public void pgsSubmit(String str) throws NumberFormatException {
            if (MainActivity.this.playGames && MainActivity.this.playGamesSignedIn) {
                try {
                    String[] strArrSplit = str.split(",");
                    final long j = Long.parseLong(strArrSplit[0].trim());
                    final long j2 = Long.parseLong(strArrSplit[1].trim());
                    final long j3 = Long.parseLong(strArrSplit[2].trim());
                    MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda5
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$pgsSubmit$2(j, j2, j3);
                        }
                    });
                } catch (Exception unused) {
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pgsSubmit$2(long j, long j2, long j3) {
            try {
                LeaderboardsClient leaderboardsClient = PlayGames.getLeaderboardsClient(MainActivity.this);
                MainActivity.this.submit(leaderboardsClient, R.string.leaderboard_wallet, j * 1000000);
                MainActivity.this.submit(leaderboardsClient, R.string.leaderboard_highest_tower, j2);
                MainActivity.this.submit(leaderboardsClient, R.string.leaderboard_plates_broken, j3);
            } catch (Exception unused) {
            }
        }

        @JavascriptInterface
        public void pgsDaily(String str) throws NumberFormatException {
            if (MainActivity.this.playGames && MainActivity.this.playGamesSignedIn) {
                try {
                    final long j = Long.parseLong(str.trim());
                    MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda6
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$pgsDaily$3(j);
                        }
                    });
                } catch (Exception unused) {
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pgsDaily$3(long j) {
            try {
                MainActivity mainActivity = MainActivity.this;
                mainActivity.submit(PlayGames.getLeaderboardsClient(mainActivity), R.string.leaderboard_daily, j);
            } catch (Exception unused) {
            }
        }

        @JavascriptInterface
        public void pgsUnlock(final String str) {
            if (MainActivity.this.playGames && MainActivity.this.playGamesSignedIn && str != null) {
                MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda8
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$pgsUnlock$4(str);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pgsUnlock$4(String str) {
            try {
                AchievementsClient achievementsClient = PlayGames.getAchievementsClient(MainActivity.this);
                for (String str2 : str.split(",")) {
                    String strGameId = MainActivity.this.gameId("achievement_" + str2.trim());
                    if (strGameId != null) {
                        achievementsClient.unlock(strGameId);
                    }
                }
            } catch (Exception unused) {
            }
        }

        @JavascriptInterface
        public void pgsShowAch() {
            if (MainActivity.this.playGames) {
                MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda13
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$pgsShowAch$6();
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pgsShowAch$6() {
            if (MainActivity.this.playGamesSignedIn) {
                MainActivity.this.showAchievements();
            } else {
                PlayGames.getGamesSignInClient(MainActivity.this).signIn().addOnCompleteListener(new OnCompleteListener() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda9
                    @Override // com.google.android.gms.tasks.OnCompleteListener
                    public final void onComplete(Task task) {
                        this.f$0.lambda$pgsShowAch$5(task);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pgsShowAch$5(Task task) {
            MainActivity.this.playGamesSignedIn = task.isSuccessful() && ((AuthenticationResult) task.getResult()).isAuthenticated();
            if (MainActivity.this.playGamesSignedIn) {
                MainActivity.this.showAchievements();
            } else {
                Toast.makeText(MainActivity.this, "Sign in to Google Play Games to see achievements", 1).show();
            }
        }

        @JavascriptInterface
        public boolean rewardReady() {
            return MainActivity.this.ads != null && MainActivity.this.ads.rewardReady();
        }

        @JavascriptInterface
        public void rewardShow() {
            if (MainActivity.this.ads == null) {
                MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda14
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$rewardShow$7();
                    }
                });
            } else {
                MainActivity.this.ads.showRewarded(new Consumer() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda1
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$rewardShow$9((Boolean) obj);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$rewardShow$7() {
            MainActivity.this.web.evaluateJavascript("window.__reward&&window.__reward(false)", null);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$rewardShow$9(final Boolean bool) {
            MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$rewardShow$8(bool);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$rewardShow$8(Boolean bool) {
            MainActivity.this.web.evaluateJavascript("window.__reward&&window.__reward(" + bool + ")", null);
        }

        @JavascriptInterface
        public void shareFile(final String str, final String str2, final String str3, final String str4) {
            new Thread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() throws IOException {
                    this.f$0.lambda$shareFile$12(str3, str2, str, str4);
                }
            }).start();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$shareFile$12(String str, final String str2, String str3, final String str4) throws IOException {
            String strReplaceAll;
            if (str == null) {
                strReplaceAll = "";
            } else {
                try {
                    strReplaceAll = str.replaceAll("[^A-Za-z0-9._-]", "-");
                } catch (Exception unused) {
                    MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda11
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$shareFile$11();
                        }
                    });
                    return;
                }
            }
            if (strReplaceAll.isEmpty() || strReplaceAll.startsWith(".")) {
                strReplaceAll = "platestack".concat(String.valueOf(str2).startsWith("video") ? ".mp4" : ".jpg");
            }
            File fileDir = ShareProvider.dir(MainActivity.this);
            File[] fileArrListFiles = fileDir.listFiles();
            if (fileArrListFiles != null) {
                for (File file : fileArrListFiles) {
                    file.delete();
                }
            }
            FileOutputStream fileOutputStream = new FileOutputStream(new File(fileDir, strReplaceAll));
            try {
                fileOutputStream.write(Base64.decode(str3, 0));
                fileOutputStream.close();
                final Uri uriUriFor = ShareProvider.uriFor(strReplaceAll);
                if (str2 == null || str2.isEmpty()) {
                    str2 = "*/*";
                }
                MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda10
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$shareFile$10(str2, uriUriFor, str4);
                    }
                });
            } finally {
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$shareFile$10(String str, Uri uri, String str2) {
            try {
                Intent intent = new Intent("android.intent.action.SEND");
                intent.setType(str);
                intent.putExtra("android.intent.extra.STREAM", uri);
                if (str2 != null && !str2.isEmpty()) {
                    intent.putExtra("android.intent.extra.TEXT", str2);
                }
                intent.setClipData(ClipData.newRawUri("", uri));
                intent.addFlags(1);
                Intent intentCreateChooser = Intent.createChooser(intent, "Share the crash");
                intentCreateChooser.addFlags(1);
                MainActivity.this.startActivity(intentCreateChooser);
            } catch (Exception unused) {
                Toast.makeText(MainActivity.this, "Couldn't open sharing", 0).show();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$shareFile$11() {
            Toast.makeText(MainActivity.this, "Couldn't save the clip", 0).show();
        }

        @JavascriptInterface
        public void pgsShow() {
            if (MainActivity.this.playGames) {
                MainActivity.this.runOnUiThread(new Runnable() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$pgsShow$14();
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pgsShow$14() {
            if (MainActivity.this.playGamesSignedIn) {
                MainActivity.this.showLeaderboards();
            } else {
                PlayGames.getGamesSignInClient(MainActivity.this).signIn().addOnCompleteListener(new OnCompleteListener() { // from class: com.platestack.game.MainActivity$Bridge$$ExternalSyntheticLambda12
                    @Override // com.google.android.gms.tasks.OnCompleteListener
                    public final void onComplete(Task task) {
                        this.f$0.lambda$pgsShow$13(task);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pgsShow$13(Task task) {
            MainActivity.this.playGamesSignedIn = task.isSuccessful() && ((AuthenticationResult) task.getResult()).isAuthenticated();
            if (MainActivity.this.playGamesSignedIn) {
                MainActivity.this.showLeaderboards();
            } else {
                Toast.makeText(MainActivity.this, "Sign in to Google Play Games to see world rankings", 1).show();
            }
        }

        @JavascriptInterface
        public void vibrate(String str) {
            try {
                String[] strArrSplit = str.split(",");
                long[] jArr = new long[strArrSplit.length + 1];
                int i = 0;
                jArr[0] = 0;
                while (i < strArrSplit.length) {
                    int i2 = i + 1;
                    jArr[i2] = Math.max(0L, Math.min(1000L, (long) Float.parseFloat(strArrSplit[i].trim())));
                    i = i2;
                }
                Vibrator vibrator = (Vibrator) MainActivity.this.getSystemService("vibrator");
                if (vibrator != null && vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        vibrator.vibrate(VibrationEffect.createWaveform(jArr, -1));
                    } else {
                        vibrator.vibrate(jArr, -1);
                    }
                }
            } catch (Exception unused) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void submit(LeaderboardsClient leaderboardsClient, int i, long j) {
        String strTrim = getString(i).trim();
        if (strTrim.isEmpty() || strTrim.startsWith("REPLACE")) {
            return;
        }
        leaderboardsClient.submitScore(strTrim, Math.max(0L, j));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String gameId(String str) {
        int identifier = getResources().getIdentifier(str, "string", getPackageName());
        if (identifier == 0) {
            return null;
        }
        String strTrim = getString(identifier).trim();
        if (strTrim.isEmpty() || strTrim.startsWith("REPLACE")) {
            return null;
        }
        return strTrim;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showAchievements() {
        PlayGames.getAchievementsClient(this).getAchievementsIntent().addOnSuccessListener(new OnSuccessListener() { // from class: com.platestack.game.MainActivity$$ExternalSyntheticLambda3
            @Override // com.google.android.gms.tasks.OnSuccessListener
            public final void onSuccess(Object obj) {
                this.f$0.lambda$showAchievements$3((Intent) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAchievements$3(Intent intent) {
        startActivityForResult(intent, 9005);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showLeaderboards() {
        PlayGames.getLeaderboardsClient(this).getAllLeaderboardsIntent().addOnSuccessListener(new OnSuccessListener() { // from class: com.platestack.game.MainActivity$$ExternalSyntheticLambda4
            @Override // com.google.android.gms.tasks.OnSuccessListener
            public final void onSuccess(Object obj) {
                this.f$0.lambda$showLeaderboards$4((Intent) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showLeaderboards$4(Intent intent) {
        startActivityForResult(intent, 9004);
    }

    @Override // android.hardware.SensorEventListener
    public void onSensorChanged(SensorEvent sensorEvent) {
        float f = sensorEvent.values[0];
        float f2 = sensorEvent.values[1];
        float f3 = sensorEvent.values[2];
        if (this.rawAccelerometer) {
            float[] fArr = this.smooth;
            float f4 = fArr[0];
            f = ((f - f4) * 0.2f) + f4;
            fArr[0] = f;
            float f5 = fArr[1];
            f2 = ((f2 - f5) * 0.2f) + f5;
            fArr[1] = f2;
            float f6 = fArr[2];
            f3 = ((f3 - f6) * 0.2f) + f6;
            fArr[2] = f3;
        }
        float fSqrt = (float) Math.sqrt((f * f) + (f2 * f2) + (f3 * f3));
        if (fSqrt < 3.0f) {
            return;
        }
        this.tiltX = (-f) / fSqrt;
        this.tiltY = f2 / fSqrt;
        this.haveReading = true;
    }

    @Override // android.app.Activity
    protected void onResume() {
        Sensor sensor;
        super.onResume();
        SensorManager sensorManager = this.sensors;
        if (sensorManager != null && (sensor = this.gravity) != null) {
            sensorManager.registerListener(this, sensor, 1);
        }
        this.web.onResume();
        this.web.evaluateJavascript("window.__appPause&&window.__appPause(false)", null);
        Shop shop = this.shop;
        if (shop != null) {
            shop.refresh();
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        this.web.evaluateJavascript("window.__appPause&&window.__appPause(true)", null);
        this.web.onPause();
        SensorManager sensorManager = this.sensors;
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.web.destroy();
        super.onDestroy();
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z) {
            getWindow().getDecorView().setSystemUiVisibility(5894);
        }
    }
}
