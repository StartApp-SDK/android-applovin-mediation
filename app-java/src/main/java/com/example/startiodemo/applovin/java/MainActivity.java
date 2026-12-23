package com.example.startiodemo.applovin.java;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Pair;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;

import com.applovin.mediation.MaxAd;
import com.applovin.mediation.MaxAdFormat;
import com.applovin.mediation.MaxAdListener;
import com.applovin.mediation.MaxAdViewAdListener;
import com.applovin.mediation.MaxAdWaterfallInfo;
import com.applovin.mediation.MaxError;
import com.applovin.mediation.MaxMediatedNetworkInfo;
import com.applovin.mediation.MaxNetworkResponseInfo;
import com.applovin.mediation.MaxReward;
import com.applovin.mediation.MaxRewardedAdListener;
import com.applovin.mediation.adapters.StartAppMediationAdapter;
import com.applovin.mediation.adapters.StartIoMediationAdapter;
import com.applovin.mediation.ads.MaxAdView;
import com.applovin.mediation.ads.MaxInterstitialAd;
import com.applovin.mediation.ads.MaxRewardedAd;
import com.applovin.mediation.nativeAds.MaxNativeAdListener;
import com.applovin.mediation.nativeAds.MaxNativeAdLoader;
import com.applovin.mediation.nativeAds.MaxNativeAdView;
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder;
import com.applovin.sdk.AppLovinMediationProvider;
import com.applovin.sdk.AppLovinSdk;
import com.applovin.sdk.AppLovinSdkInitializationConfiguration;
import com.google.android.gms.ads.identifier.AdvertisingIdClient;
import com.startapp.sdk.adsbase.StartAppSDK;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class MainActivity extends AppCompatActivity {
    private static final String LOG_TAG = MainActivity.class.getSimpleName();

    // MAX test mode: true bypasses your MAX waterfall; see README.md, section Testing
    private static final boolean TEST_ADS = true;

    // TODO put your AppLovin SDK key here
    private static final String SDK_KEY = "i5rv5A3kmLsSHaPHEVzuMoNBquz1mbUhin3U0Ot8JWqE1ii8AcSeMSUn9FuLeGSPAxxWvAW36My_MND1TWAKST";

    // TODO put your production Ad Units here to test the integration
    public static final String INTERSTITIAL_AD_UNIT_ID = "1a303ba90ea92c42";
    public static final String REWARDED_AD_UNIT_ID = "2610e10e6c9422a8";
    public static final String BANNER_AD_UNIT_ID = "07ce6384f0204cb7";
    public static final String MREC_AD_UNIT_ID = "adc310d2c957a3b2";
    public static final String NATIVE_AD_UNIT_ID = "f99ffbedde6bf994";

    /**
     * Mediation adapter class names of Start.io, as set in the MAX custom network.
     */
    private static final List<String> ADAPTER_CLASSES = Arrays.asList(
            StartIoMediationAdapter.class.getName(),
            StartAppMediationAdapter.class.getName()
    );

    enum AdState {
        IDLE,
        LOADING,
        VISIBLE,
    }

    private static final MutableLiveData<Boolean> initialized = new MutableLiveData<>(null);

    private final MutableLiveData<Pair<MaxInterstitialAd, AdState>> interstitialLiveData = new MutableLiveData<>();
    private final MutableLiveData<Pair<MaxRewardedAd, AdState>> rewardedLiveData = new MutableLiveData<>();
    private final MutableLiveData<Pair<MaxAdView, AdState>> bannerLiveData = new MutableLiveData<>();
    private final MutableLiveData<Pair<MaxAdView, AdState>> mrecLiveData = new MutableLiveData<>();
    private final MutableLiveData<Pair<MaxNativeAdView, AdState>> nativeLiveData = new MutableLiveData<>();

    private ViewGroup bannerContainer;
    private ViewGroup mrecContainer;
    private ViewGroup nativeContainer;

    @NonNull
    private final AdUnits adUnits = new AdUnits.Builder()
            .interstitial(INTERSTITIAL_AD_UNIT_ID)
            .rewarded(REWARDED_AD_UNIT_ID)
            .banner(BANNER_AD_UNIT_ID)
            .mrec(MREC_AD_UNIT_ID)
            .nativeAd(NATIVE_AD_UNIT_ID)
            .build();

    @Nullable
    private MaxNativeAdLoader nativeAdLoader;

    @Nullable
    private MaxAd nativeAd;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);

        setTitle("AppLovin " + AppLovinSdk.VERSION + " - Start.io " + StartAppSDK.getVersion());

        setContentView(R.layout.activity_main);

        // region UI initialization

        View loadInterstitial = findViewById(R.id.load_interstitial);
        View showInterstitial = findViewById(R.id.show_interstitial);
        View loadRewarded = findViewById(R.id.load_rewarded);
        View showRewarded = findViewById(R.id.show_rewarded);
        View loadBanner = findViewById(R.id.load_banner);
        View showBanner = findViewById(R.id.show_banner);
        View hideBanner = findViewById(R.id.hide_banner);
        View loadMrec = findViewById(R.id.load_mrec);
        View showMrec = findViewById(R.id.show_mrec);
        View hideMrec = findViewById(R.id.hide_mrec);
        View loadNative = findViewById(R.id.load_native);
        View showNative = findViewById(R.id.show_native);
        View hideNative = findViewById(R.id.hide_native);
        View openMediationDebugger = findViewById(R.id.open_mediation_debugger);
        bannerContainer = findViewById(R.id.banner_container);
        mrecContainer = findViewById(R.id.mrec_container);
        nativeContainer = findViewById(R.id.native_container);

        loadInterstitial.setOnClickListener(this::loadInterstitial);
        showInterstitial.setOnClickListener(this::showInterstitial);
        loadRewarded.setOnClickListener(this::loadRewarded);
        showRewarded.setOnClickListener(this::showRewarded);
        loadBanner.setOnClickListener(this::loadBanner);
        showBanner.setOnClickListener(this::showBanner);
        hideBanner.setOnClickListener(this::hideBanner);
        loadMrec.setOnClickListener(this::loadMrec);
        showMrec.setOnClickListener(this::showMrec);
        hideMrec.setOnClickListener(this::hideMrec);
        loadNative.setOnClickListener(this::loadNative);
        showNative.setOnClickListener(this::showNative);
        hideNative.setOnClickListener(this::hideNative);
        openMediationDebugger.setOnClickListener(v -> AppLovinSdk.getInstance(getApplicationContext()).showMediationDebugger());

        interstitialLiveData.observe(this, pair -> {
            loadInterstitial.setEnabled(isLoadButtonEnabled(pair));
            showInterstitial.setEnabled(isShowButtonEnabled(pair));
        });

        rewardedLiveData.observe(this, pair -> {
            loadRewarded.setEnabled(isLoadButtonEnabled(pair));
            showRewarded.setEnabled(isShowButtonEnabled(pair));
        });

        bannerLiveData.observe(this, pair -> {
            loadBanner.setEnabled(isLoadButtonEnabled(pair));
            showBanner.setEnabled(isShowButtonEnabled(pair));
            hideBanner.setEnabled(isHideButtonVisible(pair));
            bannerContainer.setVisibility(isHideButtonVisible(pair) ? View.VISIBLE : View.GONE);
        });

        mrecLiveData.observe(this, pair -> {
            loadMrec.setEnabled(isLoadButtonEnabled(pair));
            showMrec.setEnabled(isShowButtonEnabled(pair));
            hideMrec.setEnabled(isHideButtonVisible(pair));
            mrecContainer.setVisibility(isHideButtonVisible(pair) ? View.VISIBLE : View.GONE);
        });

        nativeLiveData.observe(this, pair -> {
            loadNative.setEnabled(isLoadButtonEnabled(pair));
            showNative.setEnabled(isShowButtonEnabled(pair));
            hideNative.setEnabled(isHideButtonVisible(pair));
            nativeContainer.setVisibility(isHideButtonVisible(pair) ? View.VISIBLE : View.GONE);
        });

        // endregion

        initialized.observe(this, value -> {
            if (value == null) {
                initialized.setValue(false);

                // Start.io test ads: keep for every test, remove in production; see README.md, section Testing
                StartAppSDK.setTestAdsEnabled(true);

                // AppLovin verbose logging: without it the AppLovin SDK drops the log lines of the adapter (see AGENTS.md); remove it in production
                AppLovinSdk.getInstance(getApplicationContext()).getSettings().setVerboseLogging(true);

                resolveAdvertisingId(getApplicationContext(), advertisingId -> {
                    List<String> list = isTestAds() && advertisingId != null ? singletonList(advertisingId) : emptyList();

                    AppLovinSdkInitializationConfiguration initConfig = AppLovinSdkInitializationConfiguration.builder(SDK_KEY)
                            .setMediationProvider(AppLovinMediationProvider.MAX)
                            .setTestDeviceAdvertisingIds(list)
                            .build();

                    AppLovinSdk.getInstance(getApplicationContext()).initialize(
                            initConfig,
                            sdkConfig -> initialized.setValue(true)
                    );
                });
            } else if (value) {
                openMediationDebugger.setEnabled(true);
                interstitialLiveData.setValue(null);
                rewardedLiveData.setValue(null);
                bannerLiveData.setValue(null);
                mrecLiveData.setValue(null);
                nativeLiveData.setValue(null);
            }
        });
    }

    @SuppressLint("AdvertisingIdPolicy")
    protected static void resolveAdvertisingId(@NonNull Context context, @NonNull Consumer<String> consumer) {
        new Thread(() -> {
            AtomicReference<String> ref = new AtomicReference<>();

            try {
                ref.set(AdvertisingIdClient.getAdvertisingIdInfo(context).getId());
            } catch (Throwable ex) {
                Log.w(LOG_TAG, ex);
            } finally {
                new Handler(Looper.getMainLooper()).post(() -> consumer.accept(ref.get()));
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        // Release the ads of this screen, they are not reused after it is destroyed.
        // An ad that is still loading is released by its load callback, see isDestroyed().
        destroyAdView(bannerLiveData);
        destroyAdView(mrecLiveData);
        destroyNativeAd();

        Pair<MaxInterstitialAd, AdState> interstitial = interstitialLiveData.getValue();
        if (interstitial != null && interstitial.first != null) {
            interstitial.first.destroy();
        }

        // MaxRewardedAd is a shared instance per ad unit, so it is not destroyed here

        super.onDestroy();
    }

    private static boolean isInitialized() {
        return Boolean.TRUE.equals(initialized.getValue());
    }

    private static <T> boolean isLoadButtonEnabled(@Nullable Pair<T, AdState> pair) {
        return (pair == null || pair.first == null && pair.second != AdState.LOADING) && isInitialized();
    }

    private static <T> boolean isShowButtonEnabled(@Nullable Pair<T, AdState> pair) {
        return pair != null && pair.first != null && pair.second != AdState.VISIBLE;
    }

    private static <T> boolean isHideButtonVisible(@Nullable Pair<T, AdState> pair) {
        return pair != null && pair.second == AdState.VISIBLE;
    }

    // region Banner & Mrec

    private void loadBanner(@NonNull View view) {
        int heightPx = getResources().getDimensionPixelSize(R.dimen.banner_height);
        ViewGroup.LayoutParams layoutParams = new FrameLayout.LayoutParams(MATCH_PARENT, heightPx, Gravity.CENTER);
        loadAdView(MaxAdFormat.BANNER, adUnits.bannerAdUnitId, layoutParams, bannerLiveData);
    }

    private void loadMrec(@NonNull View view) {
        int widthPx = getResources().getDimensionPixelSize(R.dimen.mrec_width);
        int heightPx = getResources().getDimensionPixelSize(R.dimen.mrec_height);
        ViewGroup.LayoutParams layoutParams = new FrameLayout.LayoutParams(widthPx, heightPx, Gravity.CENTER);
        loadAdView(MaxAdFormat.MREC, adUnits.mrecAdUnitId, layoutParams, mrecLiveData);
    }

    private void showBanner(@NonNull View view) {
        showAdView(bannerLiveData, bannerContainer);
    }

    private void showMrec(@NonNull View view) {
        showAdView(mrecLiveData, mrecContainer);
    }

    private void hideBanner(@NonNull View view) {
        hideAdView(bannerLiveData, bannerContainer);
    }

    private void hideMrec(@NonNull View view) {
        hideAdView(mrecLiveData, mrecContainer);
    }

    private void loadAdView(@NonNull MaxAdFormat format, @NonNull String adUnitId, @NonNull ViewGroup.LayoutParams layoutParams, @NonNull MutableLiveData<Pair<MaxAdView, AdState>> liveData) {
        liveData.setValue(new Pair<>(null, AdState.LOADING));

        MaxAdView adView = new MaxAdView(adUnitId, format);
        adView.setListener(new MaxAdViewAdListener() {
            @Override
            public void onAdLoaded(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadAdView: onAdLoaded: " + ad);

                if (isDestroyed()) {
                    destroyAdView(adView);
                    return;
                }

                if (isAllowedAd(ad)) {
                    // An auto-refresh of a loaded or visible ad keeps its state
                    Pair<MaxAdView, AdState> pair = liveData.getValue();
                    if (pair != null && pair.second == AdState.LOADING) {
                        liveData.setValue(new Pair<>(adView, AdState.IDLE));
                    }
                } else {
                    liveData.setValue(null);
                    destroyAdView(adView);
                }
            }

            @Override
            public void onAdLoadFailed(@NonNull String adUnitId, @NonNull MaxError error) {
                Log.w(LOG_TAG, "loadAdView: onAdLoadFailed: " + error);

                if (isDestroyed()) {
                    destroyAdView(adView);
                    return;
                }

                // A failed auto-refresh of a visible ad keeps the current ad on screen
                Pair<MaxAdView, AdState> pair = liveData.getValue();
                if (pair != null && pair.second == AdState.LOADING) {
                    liveData.setValue(null);
                    destroyAdView(adView);
                }
            }

            @Override
            public void onAdExpanded(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "onAdExpanded: " + ad);
            }

            @Override
            public void onAdCollapsed(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "onAdCollapsed: " + ad);
            }

            @Override
            public void onAdDisplayed(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "onAdDisplayed: " + ad);
            }

            @Override
            public void onAdHidden(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "onAdHidden: " + ad);
            }

            @Override
            public void onAdClicked(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "onAdClicked: " + ad);
            }

            @Override
            public void onAdDisplayFailed(@NonNull MaxAd ad, @NonNull MaxError error) {
                Log.v(LOG_TAG, "onAdDisplayFailed: " + ad + ", error: " + error);
            }
        });

        adView.setLayoutParams(layoutParams);
        adView.loadAd();
    }

    private void showAdView(@NonNull MutableLiveData<Pair<MaxAdView, AdState>> liveData, @NonNull ViewGroup container) {
        Pair<MaxAdView, AdState> pair = liveData.getValue();
        if (pair != null && pair.first != null) {
            container.removeAllViews();
            container.addView(pair.first);
            liveData.setValue(new Pair<>(pair.first, AdState.VISIBLE));
        } else {
            Toast.makeText(this, "AdView is not ready", Toast.LENGTH_SHORT).show();
        }
    }

    private void hideAdView(@NonNull MutableLiveData<Pair<MaxAdView, AdState>> liveData, @NonNull ViewGroup container) {
        destroyAdView(liveData);

        container.removeAllViews();
        liveData.setValue(new Pair<>(null, AdState.IDLE));
    }

    private static void destroyAdView(@NonNull MutableLiveData<Pair<MaxAdView, AdState>> liveData) {
        Pair<MaxAdView, AdState> pair = liveData.getValue();
        if (pair != null && pair.first != null) {
            destroyAdView(pair.first);
        }
    }

    /**
     * Stops auto-refresh and releases the ad view, removing it from the screen if it is shown.
     */
    private static void destroyAdView(@NonNull MaxAdView adView) {
        adView.setListener(null);

        if (adView.getParent() instanceof ViewGroup) {
            ((ViewGroup) adView.getParent()).removeView(adView);
        }

        adView.destroy();
    }

    // endregion

    // region Native

    private void loadNative(@NonNull View view) {
        nativeLiveData.setValue(new Pair<>(null, AdState.LOADING));

        destroyNativeAd();

        MaxNativeAdLoader loader = new MaxNativeAdLoader(adUnits.nativeAdUnitId);
        nativeAdLoader = loader;
        loader.setNativeAdListener(new MaxNativeAdListener() {
            @Override
            public void onNativeAdLoaded(@Nullable MaxNativeAdView adView, @NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadNative: onNativeAdLoaded: " + adView + ", " + ad);

                if (isDestroyed()) {
                    loader.destroy(ad);
                    loader.destroy();
                    return;
                }

                nativeAd = ad;

                if (adView != null && isAllowedAd(ad)) {
                    nativeLiveData.setValue(new Pair<>(adView, AdState.IDLE));
                } else {
                    nativeLiveData.setValue(null);
                    destroyNativeAd();
                }
            }

            @Override
            public void onNativeAdLoadFailed(@NonNull String adUnitId, @NonNull MaxError error) {
                Log.w(LOG_TAG, "loadNative: onNativeAdLoadFailed: " + error);

                nativeLiveData.setValue(null);
                destroyNativeAd();
            }

            @Override
            public void onNativeAdClicked(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "onNativeAdClicked: " + ad);
            }
        });

        loader.loadAd(createNativeAdView());
    }

    /**
     * @return the view of {@code R.layout.native_ad_view}, which shows the icon and the main image of the ad
     */
    @NonNull
    private MaxNativeAdView createNativeAdView() {
        MaxNativeAdViewBinder binder = new MaxNativeAdViewBinder.Builder(R.layout.native_ad_view)
                .setIconImageViewId(R.id.native_icon)
                .setTitleTextViewId(R.id.native_title)
                .setAdvertiserTextViewId(R.id.native_advertiser)
                .setStarRatingContentViewGroupId(R.id.native_star_rating)
                .setOptionsContentViewGroupId(R.id.native_options)
                .setBodyTextViewId(R.id.native_body)
                .setMediaContentViewGroupId(R.id.native_media)
                .setCallToActionButtonId(R.id.native_call_to_action)
                .build();
        return new MaxNativeAdView(binder, this);
    }

    private void showNative(@NonNull View view) {
        Pair<MaxNativeAdView, AdState> pair = nativeLiveData.getValue();
        if (pair != null && pair.first != null) {
            nativeContainer.removeAllViews();
            nativeContainer.addView(pair.first);
            nativeLiveData.setValue(new Pair<>(pair.first, AdState.VISIBLE));
        } else {
            Toast.makeText(this, "Native is not ready", Toast.LENGTH_SHORT).show();
            nativeLiveData.setValue(null);
        }
    }

    private void hideNative(@NonNull View view) {
        nativeContainer.removeAllViews();
        nativeLiveData.setValue(null);

        destroyNativeAd();
    }

    /**
     * Releases the loaded native ad and its loader.
     */
    private void destroyNativeAd() {
        if (nativeAdLoader != null) {
            if (nativeAd != null) {
                nativeAdLoader.destroy(nativeAd);
            }

            nativeAdLoader.destroy();
        }

        nativeAdLoader = null;
        nativeAd = null;
    }

    // endregion

    // region Interstitial

    private void loadInterstitial(@NonNull View view) {
        interstitialLiveData.setValue(new Pair<>(null, AdState.LOADING));

        MaxInterstitialAd interstitialAd = new MaxInterstitialAd(adUnits.interstitialAdUnitId);
        interstitialAd.setListener(new MaxAdListener() {
            @Override
            public void onAdLoaded(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadInterstitial: onAdLoaded: " + ad);

                if (isDestroyed()) {
                    interstitialAd.destroy();
                    return;
                }

                if (isAllowedAd(ad)) {
                    interstitialLiveData.setValue(new Pair<>(interstitialAd, AdState.IDLE));
                } else {
                    interstitialLiveData.setValue(null);
                    interstitialAd.destroy();
                }
            }

            @Override
            public void onAdLoadFailed(@NonNull String adUnitId, @NonNull MaxError error) {
                Log.w(LOG_TAG, "loadInterstitial: onAdLoadFailed: " + error);

                interstitialLiveData.setValue(null);
                interstitialAd.destroy();
            }

            @Override
            public void onAdDisplayed(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadInterstitial: onAdDisplayed: " + ad);
            }

            @Override
            public void onAdDisplayFailed(@NonNull MaxAd ad, @NonNull MaxError error) {
                Log.w(LOG_TAG, "loadInterstitial: onAdDisplayFailed: " + error);

                interstitialAd.destroy();
            }

            @Override
            public void onAdHidden(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadInterstitial: onAdHidden: " + ad);

                // The shown ad is not reused
                interstitialAd.destroy();
            }

            @Override
            public void onAdClicked(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadInterstitial: onAdClicked: " + ad);
            }
        });

        interstitialAd.loadAd();
    }

    public void showInterstitial(@NonNull View view) {
        Pair<MaxInterstitialAd, AdState> pair = interstitialLiveData.getValue();
        if (pair != null && pair.first != null) {
            interstitialLiveData.setValue(null);

            pair.first.showAd(this);
        } else {
            Toast.makeText(this, "Interstitial is not ready", Toast.LENGTH_SHORT).show();
        }
    }

    // endregion

    // region Rewarded

    private void loadRewarded(@NonNull View view) {
        rewardedLiveData.setValue(new Pair<>(null, AdState.LOADING));

        MaxRewardedAd rewardedAd = MaxRewardedAd.getInstance(adUnits.rewardedAdUnitId);
        rewardedAd.setListener(new MaxRewardedAdListener() {
            @Override
            public void onAdLoaded(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadRewarded: onAdLoaded: " + ad);

                if (isAllowedAd(ad)) {
                    rewardedLiveData.setValue(new Pair<>(rewardedAd, AdState.IDLE));
                } else {
                    rewardedLiveData.setValue(null);
                }
            }

            @Override
            public void onAdLoadFailed(@NonNull String adUnitId, @NonNull MaxError error) {
                Log.w(LOG_TAG, "loadRewarded: onAdLoadFailed: " + error);

                rewardedLiveData.setValue(null);
            }

            @Override
            public void onAdDisplayed(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadRewarded: onAdDisplayed: " + ad);
            }

            @Override
            public void onAdDisplayFailed(@NonNull MaxAd ad, @NonNull MaxError error) {
                Log.w(LOG_TAG, "loadRewarded: onAdDisplayFailed: " + error);
            }

            @Override
            public void onAdHidden(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadRewarded: onAdHidden: " + ad);
            }

            @Override
            public void onAdClicked(@NonNull MaxAd ad) {
                Log.v(LOG_TAG, "loadRewarded: onAdClicked: " + ad);
            }

            @Override
            public void onUserRewarded(@NonNull MaxAd ad, @NonNull MaxReward reward) {
                Log.v(LOG_TAG, "loadRewarded: onUserRewarded: " + reward);

                Toast.makeText(getApplicationContext(), "User earned a reward", Toast.LENGTH_SHORT).show();
            }
        });

        rewardedAd.loadAd();
    }

    public void showRewarded(@NonNull View view) {
        Pair<MaxRewardedAd, AdState> pair = rewardedLiveData.getValue();
        if (pair != null && pair.first != null) {
            rewardedLiveData.setValue(null);

            pair.first.showAd(this);
        } else {
            Toast.makeText(this, "Rewarded is not ready", Toast.LENGTH_SHORT).show();
        }
    }

    // endregion

    // region Production ad check

    @Nullable
    private static String adapterOf(@NonNull MaxAd ad) {
        MaxAdWaterfallInfo waterfall = ad.getWaterfall();
        if (waterfall != null) {
            for (MaxNetworkResponseInfo responseInfo : waterfall.getNetworkResponses()) {
                if (responseInfo != null && responseInfo.getAdLoadState() == MaxNetworkResponseInfo.AdLoadState.AD_LOADED) {
                    MaxMediatedNetworkInfo mediatedNetwork = responseInfo.getMediatedNetwork();
                    return mediatedNetwork != null ? mediatedNetwork.getAdapterClassName() : null;
                }
            }
        }

        return null;
    }

    @SuppressWarnings("SimplifiableConditionalExpression")
    private static boolean isTestAds() {
        return BuildConfig.FORCE_PRODUCTION_ADS ? false : TEST_ADS;
    }

    private boolean isAllowedAd(@NonNull MaxAd ad) {
        String adapter = adapterOf(ad);

        Log.v(LOG_TAG, "isAllowedAd: adapter: " + adapter);

        if (isTestAds() || ADAPTER_CLASSES.contains(adapter)) {
            return true;
        }

        Toast.makeText(getApplicationContext(), "Non-Start.io production ad skipped", Toast.LENGTH_SHORT).show();
        return false;
    }

    // endregion

    // region Ad units

    static class AdUnits {
        @NonNull
        final String interstitialAdUnitId;

        @NonNull
        final String rewardedAdUnitId;

        @NonNull
        final String bannerAdUnitId;

        @NonNull
        final String mrecAdUnitId;

        @NonNull
        final String nativeAdUnitId;

        private AdUnits(@NonNull Builder builder) {
            interstitialAdUnitId = builder.interstitial;
            rewardedAdUnitId = builder.rewarded;
            bannerAdUnitId = builder.banner;
            mrecAdUnitId = builder.mrec;
            nativeAdUnitId = builder.nativeAd;
        }

        @SuppressWarnings("SameParameterValue")
        static class Builder {
            @NonNull
            private String interstitial = "";

            @NonNull
            private String rewarded = "";

            @NonNull
            private String banner = "";

            @NonNull
            private String mrec = "";

            @NonNull
            private String nativeAd = "";

            @NonNull
            Builder interstitial(@NonNull String adUnitId) {
                interstitial = adUnitId;
                return this;
            }

            @NonNull
            Builder rewarded(@NonNull String adUnitId) {
                rewarded = adUnitId;
                return this;
            }

            @NonNull
            Builder banner(@NonNull String adUnitId) {
                banner = adUnitId;
                return this;
            }

            @NonNull
            Builder mrec(@NonNull String adUnitId) {
                mrec = adUnitId;
                return this;
            }

            @NonNull
            Builder nativeAd(@NonNull String adUnitId) {
                nativeAd = adUnitId;
                return this;
            }

            /**
             * An ad unit ID that is not set is an empty string.
             */
            @NonNull
            AdUnits build() {
                return new AdUnits(this);
            }
        }
    }
    // endregion
}
