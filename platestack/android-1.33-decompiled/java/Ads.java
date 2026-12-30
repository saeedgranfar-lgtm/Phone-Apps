package com.platestack.game;

import android.app.Activity;
import android.os.SystemClock;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.OnUserEarnedRewardListener;
import com.google.android.gms.ads.initialization.InitializationStatus;
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardItem;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.ump.ConsentForm;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.FormError;
import com.google.android.ump.UserMessagingPlatform;
import java.util.function.Consumer;

/* loaded from: classes2.dex */
final class Ads {
    private static final long MIN_GAP_MS = 120000;
    private static final int ROUNDS_BETWEEN = 3;
    private final Activity activity;
    private volatile InterstitialAd ad;
    private ConsentInformation consent;
    private long lastShown = -120000;
    private boolean loading;
    private boolean loadingRewarded;
    private final Runnable onClosed;
    private volatile RewardedAd rewarded;
    private int roundsSince;
    private final Shop shop;
    private boolean started;

    static /* synthetic */ void lambda$showPrivacyOptions$9(FormError formError) {
    }

    Ads(Activity activity, Shop shop, Runnable runnable) {
        this.activity = activity;
        this.shop = shop;
        this.onClosed = runnable;
    }

    void start() {
        ConsentInformation consentInformation = UserMessagingPlatform.getConsentInformation(this.activity);
        this.consent = consentInformation;
        consentInformation.requestConsentInfoUpdate(this.activity, new ConsentRequestParameters.Builder().build(), new ConsentInformation.OnConsentInfoUpdateSuccessListener() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda7
            @Override // com.google.android.ump.ConsentInformation.OnConsentInfoUpdateSuccessListener
            public final void onConsentInfoUpdateSuccess() {
                this.f$0.lambda$start$1();
            }
        }, new ConsentInformation.OnConsentInfoUpdateFailureListener() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda8
            @Override // com.google.android.ump.ConsentInformation.OnConsentInfoUpdateFailureListener
            public final void onConsentInfoUpdateFailure(FormError formError) {
                this.f$0.lambda$start$2(formError);
            }
        });
        if (this.consent.canRequestAds()) {
            initAds();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$start$0(FormError formError) {
        initAds();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$start$1() {
        UserMessagingPlatform.loadAndShowConsentFormIfRequired(this.activity, new ConsentForm.OnConsentFormDismissedListener() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda9
            @Override // com.google.android.ump.ConsentForm.OnConsentFormDismissedListener
            public final void onConsentFormDismissed(FormError formError) {
                this.f$0.lambda$start$0(formError);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$start$2(FormError formError) {
        initAds();
    }

    private void initAds() {
        ConsentInformation consentInformation;
        if (this.started || (consentInformation = this.consent) == null || !consentInformation.canRequestAds()) {
            return;
        }
        this.started = true;
        new Thread(new Runnable() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$initAds$5();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$initAds$4(InitializationStatus initializationStatus) {
        this.activity.runOnUiThread(new Runnable() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$initAds$3();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$initAds$5() {
        MobileAds.initialize(this.activity, new OnInitializationCompleteListener() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda4
            @Override // com.google.android.gms.ads.initialization.OnInitializationCompleteListener
            public final void onInitializationComplete(InitializationStatus initializationStatus) {
                this.f$0.lambda$initAds$4(initializationStatus);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$initAds$3() {
        load();
        loadRewarded();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void load() {
        if (!this.started || this.shop.owned() || this.ad != null || this.loading) {
            return;
        }
        this.loading = true;
        Activity activity = this.activity;
        InterstitialAd.load(activity, activity.getString(R.string.admob_interstitial), new AdRequest.Builder().build(), new InterstitialAdLoadCallback() { // from class: com.platestack.game.Ads.1
            @Override // com.google.android.gms.ads.AdLoadCallback
            public void onAdLoaded(InterstitialAd interstitialAd) {
                Ads.this.loading = false;
                Ads.this.ad = interstitialAd;
            }

            @Override // com.google.android.gms.ads.AdLoadCallback
            public void onAdFailedToLoad(LoadAdError loadAdError) {
                Ads.this.loading = false;
                Ads.this.ad = null;
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadRewarded() {
        if (this.started && this.rewarded == null && !this.loadingRewarded) {
            this.loadingRewarded = true;
            Activity activity = this.activity;
            RewardedAd.load(activity, activity.getString(R.string.admob_rewarded), new AdRequest.Builder().build(), new RewardedAdLoadCallback() { // from class: com.platestack.game.Ads.2
                @Override // com.google.android.gms.ads.AdLoadCallback
                public void onAdLoaded(RewardedAd rewardedAd) {
                    Ads.this.loadingRewarded = false;
                    Ads.this.rewarded = rewardedAd;
                }

                @Override // com.google.android.gms.ads.AdLoadCallback
                public void onAdFailedToLoad(LoadAdError loadAdError) {
                    Ads.this.loadingRewarded = false;
                    Ads.this.rewarded = null;
                }
            });
        }
    }

    boolean rewardReady() {
        if (this.rewarded == null) {
            this.activity.runOnUiThread(new Runnable() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.loadRewarded();
                }
            });
        }
        return this.rewarded != null;
    }

    void showRewarded(final Consumer<Boolean> consumer) {
        this.activity.runOnUiThread(new Runnable() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$showRewarded$7(consumer);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showRewarded$7(final Consumer consumer) {
        RewardedAd rewardedAd = this.rewarded;
        if (rewardedAd == null) {
            consumer.accept(false);
            loadRewarded();
        } else {
            this.rewarded = null;
            final boolean[] zArr = {false};
            rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() { // from class: com.platestack.game.Ads.3
                @Override // com.google.android.gms.ads.FullScreenContentCallback
                public void onAdDismissedFullScreenContent() {
                    synchronized (Ads.this) {
                        Ads.this.lastShown = SystemClock.elapsedRealtime();
                        Ads.this.roundsSince = 0;
                    }
                    consumer.accept(Boolean.valueOf(zArr[0]));
                    Ads.this.loadRewarded();
                }

                @Override // com.google.android.gms.ads.FullScreenContentCallback
                public void onAdFailedToShowFullScreenContent(AdError adError) {
                    consumer.accept(false);
                    Ads.this.loadRewarded();
                }
            });
            rewardedAd.show(this.activity, new OnUserEarnedRewardListener() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda1
                @Override // com.google.android.gms.ads.OnUserEarnedRewardListener
                public final void onUserEarnedReward(RewardItem rewardItem) {
                    Ads.lambda$showRewarded$6(zArr, rewardItem);
                }
            });
        }
    }

    static /* synthetic */ void lambda$showRewarded$6(boolean[] zArr, RewardItem rewardItem) {
        zArr[0] = true;
    }

    synchronized boolean maybeShow() {
        this.roundsSince++;
        final InterstitialAd interstitialAd = this.ad;
        long jElapsedRealtime = SystemClock.elapsedRealtime();
        if (!this.shop.owned() && interstitialAd != null && this.roundsSince >= 3 && jElapsedRealtime - this.lastShown >= MIN_GAP_MS) {
            this.roundsSince = 0;
            this.lastShown = jElapsedRealtime;
            this.ad = null;
            this.activity.runOnUiThread(new Runnable() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$maybeShow$8(interstitialAd);
                }
            });
            return true;
        }
        if (interstitialAd == null) {
            this.activity.runOnUiThread(new Runnable() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.load();
                }
            });
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$maybeShow$8(InterstitialAd interstitialAd) {
        interstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() { // from class: com.platestack.game.Ads.4
            @Override // com.google.android.gms.ads.FullScreenContentCallback
            public void onAdDismissedFullScreenContent() {
                Ads.this.onClosed.run();
                Ads.this.load();
            }

            @Override // com.google.android.gms.ads.FullScreenContentCallback
            public void onAdFailedToShowFullScreenContent(AdError adError) {
                Ads.this.onClosed.run();
                Ads.this.load();
            }
        });
        interstitialAd.show(this.activity);
    }

    boolean privacyOptionsRequired() {
        ConsentInformation consentInformation = this.consent;
        return consentInformation != null && consentInformation.getPrivacyOptionsRequirementStatus() == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    void showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(this.activity, new ConsentForm.OnConsentFormDismissedListener() { // from class: com.platestack.game.Ads$$ExternalSyntheticLambda10
            @Override // com.google.android.ump.ConsentForm.OnConsentFormDismissedListener
            public final void onConsentFormDismissed(FormError formError) {
                Ads.lambda$showPrivacyOptions$9(formError);
            }
        });
    }
}
